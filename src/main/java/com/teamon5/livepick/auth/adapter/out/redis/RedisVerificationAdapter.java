package com.teamon5.livepick.auth.adapter.out.redis;

import com.teamon5.livepick.auth.application.port.out.EmailVerificationPort;
import com.teamon5.livepick.auth.domain.exception.AuthErrorCode;
import com.teamon5.livepick.auth.domain.exception.BusinessException;
import com.teamon5.livepick.auth.domain.vo.EmailAddress;
import com.teamon5.livepick.auth.domain.vo.OtpCode;
import com.teamon5.livepick.auth.domain.vo.VerificationPurpose;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Repository;

/**
 * Redis 기반 이메일 OTP 도전(최대 3회 오답 시 즉시 폐기) 및 1회용 Proof 저장 어댑터
 */
@Repository
@RequiredArgsConstructor
public class RedisVerificationAdapter implements EmailVerificationPort {

    private static final int MAX_OTP_FAILED_ATTEMPTS = 3;
    private static final String KEY_CODE = "auth:otp:code:";
    private static final String KEY_FAIL = "auth:otp:fail:";
    private static final String KEY_RATE = "auth:otp:rate:";
    private static final String KEY_PROOF = "auth:otp:proof:";
    private static final String KEY_CONSUMED_PROOF = "auth:otp:proof:consumed:";

    private static final DefaultRedisScript<Long> RATE_LIMIT_SCRIPT = new DefaultRedisScript<>(
        """
        local count = redis.call('INCR', KEYS[1])
        if count == 1 then
            redis.call('EXPIRE', KEYS[1], tonumber(ARGV[1]))
        end
        return count
        """,
        Long.class
    );

    private static final DefaultRedisScript<Long> VERIFY_OTP_SCRIPT = new DefaultRedisScript<>(
        """
        local stored = redis.call('GET', KEYS[1])
        if not stored then
            return 0
        end
        if stored ~= ARGV[1] then
            local failures = redis.call('INCR', KEYS[2])
            if failures == 1 then
                local ttl = redis.call('TTL', KEYS[1])
                if ttl > 0 then
                    redis.call('EXPIRE', KEYS[2], ttl)
                end
            end
            if failures >= tonumber(ARGV[4]) then
                redis.call('DEL', KEYS[1], KEYS[2])
            end
            return -1
        end
        redis.call('DEL', KEYS[1], KEYS[2])
        redis.call('SET', KEYS[3], ARGV[2], 'EX', tonumber(ARGV[3]))
        return 1
        """,
        Long.class
    );

    private static final DefaultRedisScript<Long> CONSUME_PROOF_SCRIPT = new DefaultRedisScript<>(
        """
        local stored = redis.call('GET', KEYS[1])
        if not stored or stored ~= ARGV[1] then
            return 0
        end
        redis.call('DEL', KEYS[1])
        return 1
        """,
        Long.class
    );

    private static final DefaultRedisScript<Long> CONSUME_PROOF_WITH_EXPIRY_SCRIPT = new DefaultRedisScript<>(
        """
        redis.replicate_commands()
        local stored = redis.call('GET', KEYS[1])
        if stored then
            if stored ~= ARGV[1] then
                return -1
            end
            local now = redis.call('TIME')
            local nowMillis = tonumber(now[1]) * 1000 + math.floor(tonumber(now[2]) / 1000)
            local ttl = redis.call('PTTL', KEYS[1])
            if ttl <= 0 then
                redis.call('DEL', KEYS[1])
                return -1
            end
            local expiresAt = nowMillis + ttl
            redis.call('DEL', KEYS[1])
            redis.call('SET', KEYS[2], tostring(expiresAt))
            redis.call('PEXPIREAT', KEYS[2], expiresAt)
            return expiresAt
        end
        local receipt = redis.call('GET', KEYS[2])
        if receipt then
            return tonumber(receipt)
        end
        return -1
        """,
        Long.class
    );

    private static final DefaultRedisScript<Long> RESTORE_PROOF_UNTIL_SCRIPT = new DefaultRedisScript<>(
        """
        redis.replicate_commands()
        if redis.call('EXISTS', KEYS[1]) == 1 then
            return 0
        end
        local now = redis.call('TIME')
        local nowMillis = tonumber(now[1]) * 1000 + math.floor(tonumber(now[2]) / 1000)
        local expiresAt = tonumber(ARGV[2])
        if expiresAt <= nowMillis then
            return 0
        end
        redis.call('SET', KEYS[1], ARGV[1])
        redis.call('PEXPIREAT', KEYS[1], expiresAt)
        return 1
        """,
        Long.class
    );

    private static final DefaultRedisScript<Long> RESTORE_PROOF_SCRIPT = new DefaultRedisScript<>(
        """
        local restored = redis.call('SET', KEYS[1], ARGV[1], 'PX', tonumber(ARGV[2]), 'NX')
        if restored then
            return 1
        end
        return 0
        """,
        Long.class
    );

    private static final DefaultRedisScript<Long> CANCEL_CHALLENGE_SCRIPT = new DefaultRedisScript<>(
        """
        local stored = redis.call('GET', KEYS[1])
        if not stored or stored ~= ARGV[1] then
            return 0
        end
        redis.call('DEL', KEYS[1], KEYS[2])
        return 1
        """,
        Long.class
    );

    private final StringRedisTemplate redisTemplate;

    @Override
    public void issueOtpChallenge(
        EmailAddress email,
        VerificationPurpose purpose,
        String otpCodeHash,
        Duration otpTtl,
        Duration rateLimitWindow,
        int maxRequests
    ) {
        String rateKey = scopedKey(KEY_RATE, purpose, email);
        Long count = redisTemplate.execute(
            RATE_LIMIT_SCRIPT,
            List.of(rateKey),
            String.valueOf(Math.max(1L, rateLimitWindow.toSeconds()))
        );
        if (count != null && count > maxRequests) {
            throw new BusinessException(AuthErrorCode.RATE_LIMITED);
        }
        redisTemplate.opsForValue().set(scopedKey(KEY_CODE, purpose, email), otpCodeHash, otpTtl);
        redisTemplate.delete(scopedKey(KEY_FAIL, purpose, email));
    }

    @Override
    public void cancelUnsentChallenge(EmailAddress email, VerificationPurpose purpose, String otpCodeHash) {
        redisTemplate.execute(
            CANCEL_CHALLENGE_SCRIPT,
            List.of(
                scopedKey(KEY_CODE, purpose, email),
                scopedKey(KEY_FAIL, purpose, email)
            ),
            otpCodeHash
        );
    }

    @Override
    public String verifyOtpAndIssueProof(
        EmailAddress email,
        VerificationPurpose purpose,
        OtpCode otpCode,
        Duration proofTtl
    ) {
        String codeKey = scopedKey(KEY_CODE, purpose, email);
        String failKey = scopedKey(KEY_FAIL, purpose, email);
        String proofKey = scopedKey(KEY_PROOF, purpose, email);
        String proofToken = UUID.randomUUID().toString();
        Long result = redisTemplate.execute(
            VERIFY_OTP_SCRIPT,
            List.of(codeKey, failKey, proofKey),
            sha256(otpCode.value()),
            sha256(proofToken),
            String.valueOf(Math.max(1L, proofTtl.toSeconds())),
            String.valueOf(MAX_OTP_FAILED_ATTEMPTS)
        );
        if (result == null || result != 1L) {
            throw new BusinessException(AuthErrorCode.INVALID_OTP_CODE);
        }
        return proofToken;
    }

    @Override
    public boolean consumeProof(EmailAddress email, VerificationPurpose purpose, String proofToken) {
        if (proofToken == null || proofToken.isBlank()) {
            return false;
        }
        Long consumed = redisTemplate.execute(
            CONSUME_PROOF_SCRIPT,
            List.of(scopedKey(KEY_PROOF, purpose, email)),
            sha256(proofToken)
        );
        return consumed != null && consumed == 1L;
    }

    @Override
    public Instant consumeProofAndGetExpiresAt(
        EmailAddress email,
        VerificationPurpose purpose,
        String proofToken
    ) {
        if (proofToken == null || proofToken.isBlank()) {
            return null;
        }
        Long expiresAtMillis = redisTemplate.execute(
            CONSUME_PROOF_WITH_EXPIRY_SCRIPT,
            List.of(
                scopedKey(KEY_PROOF, purpose, email),
                scopedKey(KEY_CONSUMED_PROOF, purpose, email) + sha256(proofToken)
            ),
            sha256(proofToken)
        );
        return expiresAtMillis == null || expiresAtMillis <= 0 ? null : Instant.ofEpochMilli(expiresAtMillis);
    }

    @Override
    public void restoreProof(EmailAddress email, VerificationPurpose purpose, String proofToken, Duration remainingTtl) {
        if (proofToken == null || proofToken.isBlank()
            || remainingTtl == null || remainingTtl.isZero() || remainingTtl.isNegative()) {
            return;
        }
        redisTemplate.execute(
            RESTORE_PROOF_SCRIPT,
            List.of(scopedKey(KEY_PROOF, purpose, email)),
            sha256(proofToken),
            String.valueOf(remainingTtl.toMillis())
        );
    }

    @Override
    public void restoreProofUntil(EmailAddress email, VerificationPurpose purpose, String proofToken, Instant expiresAt) {
        if (proofToken == null || proofToken.isBlank() || expiresAt == null) {
            return;
        }
        redisTemplate.execute(
            RESTORE_PROOF_UNTIL_SCRIPT,
            List.of(scopedKey(KEY_PROOF, purpose, email)),
            sha256(proofToken),
            String.valueOf(expiresAt.toEpochMilli())
        );
    }

    private static String scopedKey(String prefix, VerificationPurpose purpose, EmailAddress email) {
        return prefix + purpose.name() + ":" + email.value();
    }

    private static String sha256(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(raw.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm is unavailable", ex);
        }
    }
}

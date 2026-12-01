package com.teamon5.livepick.auth.adapter.out.redis;

import com.teamon5.livepick.auth.domain.exception.AuthErrorCode;
import com.teamon5.livepick.auth.domain.exception.BusinessException;
import com.teamon5.livepick.auth.domain.vo.EmailAddress;
import com.teamon5.livepick.auth.domain.vo.OtpCode;
import com.teamon5.livepick.auth.domain.vo.VerificationPurpose;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import org.mockito.ArgumentCaptor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.RedisScript;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class RedisVerificationAdapterTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOps;

    private RedisVerificationAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new RedisVerificationAdapter(redisTemplate);
    }

    @Test
    void enforcesRateLimitAndSavesOtpChallenge() {
        given(redisTemplate.execute(any(RedisScript.class), eq(List.of("auth:otp:rate:SIGNUP:user@example.com")), eq("60")))
            .willReturn(1L);
        given(redisTemplate.opsForValue()).willReturn(valueOps);

        adapter.issueOtpChallenge(
            EmailAddress.of("User@Example.com"),
            VerificationPurpose.SIGNUP,
            "hashed-otp",
            Duration.ofMinutes(3),
            Duration.ofMinutes(1),
            3
        );

        verify(valueOps).set("auth:otp:code:SIGNUP:user@example.com", "hashed-otp", Duration.ofMinutes(3));
        verify(redisTemplate).delete("auth:otp:fail:SIGNUP:user@example.com");
    }

    @Test
    void throwsRateLimitedWhenExceedingMaxRequests() {
        given(redisTemplate.execute(any(RedisScript.class), eq(List.of("auth:otp:rate:SIGNUP:user@example.com")), eq("60")))
            .willReturn(4L);

        assertThatThrownBy(() -> adapter.issueOtpChallenge(
            EmailAddress.of("user@example.com"),
            VerificationPurpose.SIGNUP,
            "hashed-otp",
            Duration.ofMinutes(3),
            Duration.ofMinutes(1),
            3
        ))
            .isInstanceOf(BusinessException.class)
            .extracting(e -> ((BusinessException) e).getErrorCode())
            .isEqualTo(AuthErrorCode.RATE_LIMITED);
    }

    @Test
    void rejectsOtpViaAtomicLuaScriptWhenInvalid() {
        given(redisTemplate.execute(
            any(RedisScript.class),
            eq(List.of(
                "auth:otp:code:SIGNUP:user@example.com",
                "auth:otp:fail:SIGNUP:user@example.com",
                "auth:otp:proof:SIGNUP:user@example.com"
            )),
            eq(sha256("999999")),
            any(String.class),
            eq("600"),
            eq("3")
        )).willReturn(-1L);

        assertThatThrownBy(() -> adapter.verifyOtpAndIssueProof(
            EmailAddress.of("user@example.com"),
            VerificationPurpose.SIGNUP,
            OtpCode.of("999999"),
            Duration.ofMinutes(10)
        ))
            .isInstanceOf(BusinessException.class)
            .extracting(e -> ((BusinessException) e).getErrorCode())
            .isEqualTo(AuthErrorCode.INVALID_OTP_CODE);
    }

    @Test
    void verifiesOtpAndIssuesOneTimeProofAtomically() {
        given(redisTemplate.execute(
            any(RedisScript.class),
            eq(List.of(
                "auth:otp:code:SIGNUP:user@example.com",
                "auth:otp:fail:SIGNUP:user@example.com",
                "auth:otp:proof:SIGNUP:user@example.com"
            )),
            eq(sha256("123456")),
            any(String.class),
            eq("600"),
            eq("3")
        )).willReturn(1L);

        String proof = adapter.verifyOtpAndIssueProof(
            EmailAddress.of("user@example.com"),
            VerificationPurpose.SIGNUP,
            OtpCode.of("123456"),
            Duration.ofMinutes(10)
        );

        assertThat(proof).isNotBlank();
    }

    @Test
    void consumesAndRestoresProof() {
        given(redisTemplate.execute(any(RedisScript.class), eq(List.of("auth:otp:proof:SIGNUP:user@example.com")),
            any(String.class)))
            .willReturn(1L);

        boolean consumed = adapter.consumeProof(EmailAddress.of("user@example.com"), VerificationPurpose.SIGNUP, "proof-1");
        adapter.restoreProof(EmailAddress.of("user@example.com"), VerificationPurpose.SIGNUP, "proof-1", Duration.ofMinutes(5));

        assertThat(consumed).isTrue();
        ArgumentCaptor<RedisScript> script = ArgumentCaptor.forClass(RedisScript.class);
        verify(redisTemplate).execute(
            script.capture(),
            eq(List.of("auth:otp:proof:SIGNUP:user@example.com")),
            eq(sha256("proof-1")),
            eq("300000")
        );
        assertThat(script.getValue().getScriptAsString()).contains("'PX'", "'NX'");
    }

    @Test
    void proofConsumeScriptRejectsSupersededTokenBeforeReceiptLookup() {
        String proofKey = "auth:otp:proof:SIGNUP:user@example.com";
        String receiptKey = "auth:otp:proof:consumed:SIGNUP:user@example.com" + sha256("proof-1");
        given(redisTemplate.execute(
            any(RedisScript.class),
            eq(List.of(proofKey, receiptKey)),
            eq(sha256("proof-1"))
        )).willReturn(1_800_000L);

        assertThat(adapter.consumeProofAndGetExpiresAt(
            EmailAddress.of("user@example.com"),
            VerificationPurpose.SIGNUP,
            "proof-1"
        )).isEqualTo(Instant.ofEpochMilli(1_800_000L));

        ArgumentCaptor<RedisScript> script = ArgumentCaptor.forClass(RedisScript.class);
        verify(redisTemplate).execute(script.capture(), eq(List.of(proofKey, receiptKey)), eq(sha256("proof-1")));
        String lua = script.getValue().getScriptAsString();
        int storedLookup = lua.indexOf("local stored = redis.call('GET', KEYS[1])");
        int storedGuard = lua.indexOf("if stored then", storedLookup);
        int supersededGuard = lua.indexOf("if stored ~= ARGV[1] then", storedGuard);
        int rejectSuperseded = lua.indexOf("return -1", supersededGuard);
        int storedBlockEnd = lua.indexOf("\nend\nlocal receipt", rejectSuperseded);
        int receiptLookup = lua.indexOf("local receipt = redis.call('GET', KEYS[2])");
        assertThat(storedLookup).isGreaterThanOrEqualTo(0);
        assertThat(storedGuard).isGreaterThan(storedLookup);
        assertThat(supersededGuard).isGreaterThan(storedGuard);
        assertThat(rejectSuperseded).isGreaterThan(supersededGuard);
        assertThat(storedBlockEnd).isGreaterThan(rejectSuperseded);
        assertThat(lua.substring(storedBlockEnd, receiptLookup)).isEqualTo("\nend\n");
    }

    @Test
    void restoresProofUntilOriginalExpiryWithoutOverwritingNewerProof() {
        Instant originalExpiry = Instant.parse("2026-12-01T10:15:30Z");

        adapter.restoreProofUntil(
            EmailAddress.of("user@example.com"),
            VerificationPurpose.SIGNUP,
            "proof-1",
            originalExpiry
        );

        ArgumentCaptor<RedisScript> script = ArgumentCaptor.forClass(RedisScript.class);
        verify(redisTemplate).execute(
            script.capture(),
            eq(List.of("auth:otp:proof:SIGNUP:user@example.com")),
            eq(sha256("proof-1")),
            eq(String.valueOf(originalExpiry.toEpochMilli()))
        );
        String lua = script.getValue().getScriptAsString();
        assertThat(lua).contains("PEXPIREAT");
        assertThat(lua.indexOf("EXISTS")).isLessThan(lua.indexOf("redis.call('SET'"));
    }

    @Test
    void cancelsUnsentChallengeViaConditionalLuaScript() {
        adapter.cancelUnsentChallenge(
            EmailAddress.of("user@example.com"),
            VerificationPurpose.SIGNUP,
            "hash-a"
        );

        verify(redisTemplate).execute(
            any(RedisScript.class),
            eq(List.of("auth:otp:code:SIGNUP:user@example.com", "auth:otp:fail:SIGNUP:user@example.com")),
            eq("hash-a")
        );
    }

    private static String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }
}

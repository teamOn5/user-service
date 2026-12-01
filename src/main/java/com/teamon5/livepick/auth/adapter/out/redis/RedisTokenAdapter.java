package com.teamon5.livepick.auth.adapter.out.redis;

import com.teamon5.livepick.auth.application.port.out.TokenStorePort;
import java.time.Duration;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Repository;

/**
 * Redis 기반 다중 기기 RTR 세션 및 jti 블랙리스트 저장 어댑터 (Lua 원자적 경계 보장)
 */
@Repository
@RequiredArgsConstructor
public class RedisTokenAdapter implements TokenStorePort {

    private static final String REFRESH_KEY_PREFIX = "auth:refresh:";
    private static final String SESSIONS_KEY_PREFIX = "auth:sessions:";
    private static final String BLACKLIST_KEY_PREFIX = "auth:blacklist:";

    private static final DefaultRedisScript<Long> SAVE_SESSION_SCRIPT = new DefaultRedisScript<>(
        """
        local ttl = tonumber(ARGV[3])
        redis.call('SET', KEYS[1], ARGV[2], 'EX', ttl)
        redis.call('SADD', KEYS[2], ARGV[1])
        redis.call('EXPIRE', KEYS[2], ttl)
        return 1
        """,
        Long.class
    );

    private static final DefaultRedisScript<Long> ROTATE_SCRIPT = new DefaultRedisScript<>(
        """
        local current = redis.call('GET', KEYS[1])
        if not current then
            return 0
        end
        if current ~= ARGV[1] then
            local devices = redis.call('SMEMBERS', KEYS[2])
            for _, dev in ipairs(devices) do
                redis.call('DEL', ARGV[4] .. dev)
            end
            redis.call('DEL', KEYS[2])
            return -1
        end
        local ttl = tonumber(ARGV[3])
        redis.call('SET', KEYS[1], ARGV[2], 'EX', ttl)
        redis.call('EXPIRE', KEYS[2], ttl)
        return 1
        """,
        Long.class
    );

    private static final DefaultRedisScript<Long> DELETE_SESSION_SCRIPT = new DefaultRedisScript<>(
        """
        redis.call('DEL', KEYS[1])
        redis.call('SREM', KEYS[2], ARGV[1])
        return 1
        """,
        Long.class
    );

    private static final DefaultRedisScript<Long> REVOKE_ALL_SESSIONS_SCRIPT = new DefaultRedisScript<>(
        """
        local devices = redis.call('SMEMBERS', KEYS[1])
        for _, dev in ipairs(devices) do
            redis.call('DEL', ARGV[1] .. dev)
        end
        redis.call('DEL', KEYS[1])
        return 1
        """,
        Long.class
    );

    private final StringRedisTemplate redisTemplate;

    @Override
    public void saveRefreshSession(String userUuid, String deviceId, String refreshTokenHash, Duration ttl) {
        redisTemplate.execute(
            SAVE_SESSION_SCRIPT,
            List.of(refreshKey(userUuid, deviceId), sessionsKey(userUuid)),
            deviceId,
            refreshTokenHash,
            String.valueOf(Math.max(1L, ttl.toSeconds()))
        );
    }

    @Override
    public RotateStatus rotateRefreshSession(
        String userUuid,
        String deviceId,
        String expectedHash,
        String newHash,
        Duration ttl
    ) {
        Long result = redisTemplate.execute(
            ROTATE_SCRIPT,
            List.of(refreshKey(userUuid, deviceId), sessionsKey(userUuid)),
            expectedHash,
            newHash,
            String.valueOf(Math.max(1L, ttl.toSeconds())),
            REFRESH_KEY_PREFIX + userUuid + ":"
        );
        if (result == null || result == 0L) {
            return RotateStatus.NOT_FOUND;
        }
        if (result == -1L) {
            return RotateStatus.REUSE_DETECTED;
        }
        return RotateStatus.ROTATED;
    }

    @Override
    public void deleteRefreshSession(String userUuid, String deviceId) {
        redisTemplate.execute(
            DELETE_SESSION_SCRIPT,
            List.of(refreshKey(userUuid, deviceId), sessionsKey(userUuid)),
            deviceId
        );
    }

    @Override
    public void revokeAllSessions(String userUuid) {
        redisTemplate.execute(
            REVOKE_ALL_SESSIONS_SCRIPT,
            List.of(sessionsKey(userUuid)),
            REFRESH_KEY_PREFIX + userUuid + ":"
        );
    }

    @Override
    public void blacklistAccessToken(String jti, Duration remainingTtl) {
        if (remainingTtl == null || remainingTtl.isZero() || remainingTtl.isNegative()) {
            return;
        }
        redisTemplate.opsForValue().set(blacklistKey(jti), "1", remainingTtl);
    }

    @Override
    public boolean isBlacklisted(String jti) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(blacklistKey(jti)));
    }

    private static String refreshKey(String userUuid, String deviceId) {
        return REFRESH_KEY_PREFIX + userUuid + ":" + deviceId;
    }

    private static String sessionsKey(String userUuid) {
        return SESSIONS_KEY_PREFIX + userUuid;
    }

    private static String blacklistKey(String jti) {
        return BLACKLIST_KEY_PREFIX + jti;
    }
}

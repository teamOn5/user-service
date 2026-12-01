package com.teamon5.livepick.auth.adapter.out.redis;

import com.teamon5.livepick.auth.application.port.out.TokenStorePort;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Repository;

/**
 * Redis 기반 다중 기기 RTR 세션 및 jti 블랙리스트 저장 어댑터
 */
@Repository
@RequiredArgsConstructor
public class RedisTokenAdapter implements TokenStorePort {

    private static final String REFRESH_KEY_PREFIX = "auth:refresh:";
    private static final String SESSIONS_KEY_PREFIX = "auth:sessions:";
    private static final String BLACKLIST_KEY_PREFIX = "auth:blacklist:";

    private static final DefaultRedisScript<Long> ROTATE_SCRIPT = new DefaultRedisScript<>(
        """
        local current = redis.call('GET', KEYS[1])
        if not current then
            return 0
        end
        if current ~= ARGV[1] then
            return -1
        end
        redis.call('SET', KEYS[1], ARGV[2], 'EX', tonumber(ARGV[3]))
        redis.call('EXPIRE', KEYS[2], tonumber(ARGV[3]))
        return 1
        """,
        Long.class
    );

    private final StringRedisTemplate redisTemplate;

    @Override
    public void saveRefreshSession(String userUuid, String deviceId, String refreshTokenHash, Duration ttl) {
        String refreshKey = refreshKey(userUuid, deviceId);
        String sessionsKey = sessionsKey(userUuid);
        redisTemplate.opsForValue().set(refreshKey, refreshTokenHash, ttl);
        redisTemplate.opsForSet().add(sessionsKey, deviceId);
        redisTemplate.expire(sessionsKey, ttl);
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
            String.valueOf(Math.max(1L, ttl.toSeconds()))
        );
        if (result == null || result == 0L) {
            return RotateStatus.NOT_FOUND;
        }
        if (result == -1L) {
            revokeAllSessions(userUuid);
            return RotateStatus.REUSE_DETECTED;
        }
        return RotateStatus.ROTATED;
    }

    @Override
    public void deleteRefreshSession(String userUuid, String deviceId) {
        redisTemplate.delete(refreshKey(userUuid, deviceId));
        redisTemplate.opsForSet().remove(sessionsKey(userUuid), deviceId);
    }

    @Override
    public void revokeAllSessions(String userUuid) {
        String sessionsKey = sessionsKey(userUuid);
        Set<String> devices = redisTemplate.opsForSet().members(sessionsKey);
        if (devices != null && !devices.isEmpty()) {
            List<String> keys = new ArrayList<>(devices.size());
            for (String deviceId : devices) {
                keys.add(refreshKey(userUuid, deviceId));
            }
            redisTemplate.delete(keys);
        }
        redisTemplate.delete(sessionsKey);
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

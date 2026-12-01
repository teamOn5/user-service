package com.teamon5.livepick.auth.adapter.out.redis;

import com.teamon5.livepick.auth.application.port.out.TokenStorePort.RotateStatus;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.RedisScript;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class RedisTokenAdapterTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOps;

    private RedisTokenAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new RedisTokenAdapter(redisTemplate);
    }

    @Test
    void savesRefreshSessionAtomicallyViaLuaScript() {
        adapter.saveRefreshSession("u1", "dev-1", "hash-1", Duration.ofDays(2));

        verify(redisTemplate).execute(
            any(RedisScript.class),
            eq(List.of("auth:refresh:u1:dev-1", "auth:sessions:u1")),
            eq("dev-1"),
            eq("hash-1"),
            eq("172800")
        );
    }

    @Test
    void rotatesRefreshSessionViaLuaScript() {
        given(redisTemplate.execute(
            any(RedisScript.class),
            eq(List.of("auth:refresh:u1:dev-1", "auth:sessions:u1")),
            eq("old-hash"),
            eq("new-hash"),
            eq("172800"),
            eq("auth:refresh:u1:")
        )).willReturn(1L);

        RotateStatus status = adapter.rotateRefreshSession("u1", "dev-1", "old-hash", "new-hash", Duration.ofDays(2));

        assertThat(status).isEqualTo(RotateStatus.ROTATED);
    }

    @Test
    void returnsReuseDetectedWhenLuaScriptRevokesAllSessions() {
        given(redisTemplate.execute(
            any(RedisScript.class),
            eq(List.of("auth:refresh:u1:dev-1", "auth:sessions:u1")),
            eq("wrong-hash"),
            eq("new-hash"),
            eq("172800"),
            eq("auth:refresh:u1:")
        )).willReturn(-1L);

        RotateStatus status = adapter.rotateRefreshSession("u1", "dev-1", "wrong-hash", "new-hash", Duration.ofDays(2));

        assertThat(status).isEqualTo(RotateStatus.REUSE_DETECTED);
    }

    @Test
    void deletesAndRevokesSessionsAtomicallyViaLuaScript() {
        adapter.deleteRefreshSession("u1", "dev-1");
        adapter.revokeAllSessions("u1");

        verify(redisTemplate).execute(
            any(RedisScript.class),
            eq(List.of("auth:refresh:u1:dev-1", "auth:sessions:u1")),
            eq("dev-1")
        );
        verify(redisTemplate).execute(
            any(RedisScript.class),
            eq(List.of("auth:sessions:u1")),
            eq("auth:refresh:u1:")
        );
    }

    @Test
    void blacklistsAndChecksAccessTokenJti() {
        given(redisTemplate.opsForValue()).willReturn(valueOps);
        given(redisTemplate.hasKey("auth:blacklist:jti-1")).willReturn(true);

        adapter.blacklistAccessToken("jti-1", Duration.ofMinutes(5));
        boolean blacklisted = adapter.isBlacklisted("jti-1");

        verify(valueOps).set("auth:blacklist:jti-1", "1", Duration.ofMinutes(5));
        assertThat(blacklisted).isTrue();
    }
}

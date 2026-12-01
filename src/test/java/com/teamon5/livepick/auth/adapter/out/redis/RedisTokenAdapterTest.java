package com.teamon5.livepick.auth.adapter.out.redis;

import com.teamon5.livepick.auth.application.port.out.TokenStorePort.RotateStatus;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.SetOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.RedisScript;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class RedisTokenAdapterTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOps;

    @Mock
    private SetOperations<String, String> setOps;

    private RedisTokenAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new RedisTokenAdapter(redisTemplate);
    }

    @Test
    void savesRefreshSessionAndTracksDeviceInSessionSet() {
        given(redisTemplate.opsForValue()).willReturn(valueOps);
        given(redisTemplate.opsForSet()).willReturn(setOps);

        adapter.saveRefreshSession("u1", "dev-1", "hash-1", Duration.ofDays(2));

        verify(valueOps).set("auth:refresh:u1:dev-1", "hash-1", Duration.ofDays(2));
        verify(setOps).add("auth:sessions:u1", "dev-1");
        verify(redisTemplate).expire("auth:sessions:u1", Duration.ofDays(2));
    }

    @Test
    void rotatesRefreshSessionViaLuaScript() {
        given(redisTemplate.execute(any(RedisScript.class), eq(List.of("auth:refresh:u1:dev-1", "auth:sessions:u1")),
            eq("old-hash"), eq("new-hash"), eq("172800")))
            .willReturn(1L);

        RotateStatus status = adapter.rotateRefreshSession("u1", "dev-1", "old-hash", "new-hash", Duration.ofDays(2));

        assertThat(status).isEqualTo(RotateStatus.ROTATED);
    }

    @Test
    void revokesAllSessionsWhenReuseDetected() {
        given(redisTemplate.execute(any(RedisScript.class), eq(List.of("auth:refresh:u1:dev-1", "auth:sessions:u1")),
            eq("wrong-hash"), eq("new-hash"), eq("172800")))
            .willReturn(-1L);
        given(redisTemplate.opsForSet()).willReturn(setOps);
        given(setOps.members("auth:sessions:u1")).willReturn(Set.of("dev-1", "dev-2"));

        RotateStatus status = adapter.rotateRefreshSession("u1", "dev-1", "wrong-hash", "new-hash", Duration.ofDays(2));

        assertThat(status).isEqualTo(RotateStatus.REUSE_DETECTED);
        verify(redisTemplate).delete(argThat((java.util.Collection<String> keys) ->
            keys != null && keys.size() == 2
                && keys.containsAll(List.of("auth:refresh:u1:dev-1", "auth:refresh:u1:dev-2"))
        ));
        verify(redisTemplate).delete("auth:sessions:u1");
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

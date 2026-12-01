package com.teamon5.livepick.auth.adapter.out.security;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * JWT 서명 키 및 만료 시간 설정
 */
@ConfigurationProperties(prefix = "auth.jwt")
public record JwtProperties(
    String secret,
    Duration accessTtl,
    Duration refreshTtl
) {
}

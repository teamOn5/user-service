package com.teamon5.livepick.auth.adapter.out.security;

import com.teamon5.livepick.auth.application.port.out.TokenProviderPort;
import com.teamon5.livepick.auth.domain.exception.AuthErrorCode;
import com.teamon5.livepick.auth.domain.exception.BusinessException;
import com.teamon5.livepick.auth.domain.model.UserRole;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Component;

/**
 * JJWT(HS256) 기반 액세스·리프레시 토큰 발급 및 파싱 어댑터
 */
@Component
public class JwtTokenAdapter implements TokenProviderPort {

    private static final String CLAIM_TYPE = "type";
    private static final String CLAIM_ROLE = "role";
    private static final String CLAIM_DEVICE_ID = "deviceId";
    private static final String TYPE_ACCESS = "access";
    private static final String TYPE_REFRESH = "refresh";

    private final SecretKey secretKey;
    private final Duration accessTtl;
    private final Duration refreshTtl;

    public JwtTokenAdapter(JwtProperties properties) {
        if (properties.secret() == null || properties.secret().getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalArgumentException("JWT secret must be at least 32 bytes.");
        }
        this.secretKey = Keys.hmacShaKeyFor(properties.secret().getBytes(StandardCharsets.UTF_8));
        this.accessTtl = properties.accessTtl();
        this.refreshTtl = properties.refreshTtl();
    }

    @Override
    public String createAccessToken(String userUuid, UserRole role) {
        Instant now = Instant.now();
        return Jwts.builder()
            .id(UUID.randomUUID().toString())
            .subject(userUuid)
            .claim(CLAIM_TYPE, TYPE_ACCESS)
            .claim(CLAIM_ROLE, role.name())
            .issuedAt(Date.from(now))
            .expiration(Date.from(now.plus(accessTtl)))
            .signWith(secretKey)
            .compact();
    }

    @Override
    public String createRefreshToken(String userUuid, String deviceId) {
        Instant now = Instant.now();
        return Jwts.builder()
            .id(UUID.randomUUID().toString())
            .subject(userUuid)
            .claim(CLAIM_TYPE, TYPE_REFRESH)
            .claim(CLAIM_DEVICE_ID, deviceId)
            .issuedAt(Date.from(now))
            .expiration(Date.from(now.plus(refreshTtl)))
            .signWith(secretKey)
            .compact();
    }

    @Override
    public AccessTokenClaims parseAccessToken(String token) {
        Claims claims = parseClaims(token, TYPE_ACCESS);
        try {
            UserRole role = UserRole.valueOf(claims.get(CLAIM_ROLE, String.class));
            return new AccessTokenClaims(
                claims.getSubject(),
                role,
                claims.getId(),
                claims.getExpiration().toInstant()
            );
        } catch (RuntimeException ex) {
            throw new BusinessException(AuthErrorCode.INVALID_TOKEN);
        }
    }

    @Override
    public RefreshTokenClaims parseRefreshToken(String token) {
        Claims claims = parseClaims(token, TYPE_REFRESH);
        String deviceId = claims.get(CLAIM_DEVICE_ID, String.class);
        if (deviceId == null || deviceId.isBlank()) {
            throw new BusinessException(AuthErrorCode.INVALID_TOKEN);
        }
        return new RefreshTokenClaims(
            claims.getSubject(),
            deviceId,
            claims.getId(),
            claims.getExpiration().toInstant()
        );
    }

    private Claims parseClaims(String token, String expectedType) {
        if (token == null || token.isBlank()) {
            throw new BusinessException(AuthErrorCode.INVALID_TOKEN);
        }
        try {
            Claims claims = Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
            if (!expectedType.equals(claims.get(CLAIM_TYPE, String.class))
                || claims.getSubject() == null
                || claims.getId() == null) {
                throw new BusinessException(AuthErrorCode.INVALID_TOKEN);
            }
            return claims;
        } catch (ExpiredJwtException ex) {
            throw new BusinessException(AuthErrorCode.TOKEN_EXPIRED);
        } catch (JwtException | IllegalArgumentException ex) {
            throw new BusinessException(AuthErrorCode.INVALID_TOKEN);
        }
    }
}

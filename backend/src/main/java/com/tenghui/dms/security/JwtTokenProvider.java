package com.tenghui.dms.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Map;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Component;

@Component
public class JwtTokenProvider {

    private final JwtProperties properties;

    public JwtTokenProvider(JwtProperties properties) {
        this.properties = properties;
    }

    public String generateAccessToken(Long userId, String username, Collection<String> roles, Collection<String> permissions) {
        Instant now = Instant.now();
        Instant exp = now.plus(properties.getAccessExpireMinutes(), ChronoUnit.MINUTES);
        return Jwts.builder()
            .issuer(properties.getIssuer())
            .subject(username)
            .issuedAt(Date.from(now))
            .expiration(Date.from(exp))
            .claim("uid", userId)
            .claim("roles", roles)
            .claim("perms", permissions)
            .claim("typ", "access")
            .signWith(secretKey())
            .compact();
    }

    public String generateRefreshToken(Long userId, String username) {
        Instant now = Instant.now();
        Instant exp = now.plus(properties.getRefreshExpireDays(), ChronoUnit.DAYS);
        return Jwts.builder()
            .issuer(properties.getIssuer())
            .subject(username)
            .issuedAt(Date.from(now))
            .expiration(Date.from(exp))
            .claim("uid", userId)
            .claim("typ", "refresh")
            .signWith(secretKey())
            .compact();
    }

    public Claims parseClaims(String token) {
        return Jwts.parser()
            .verifyWith(secretKey())
            .build()
            .parseSignedClaims(token)
            .getPayload();
    }

    public boolean isAccessToken(String token) {
        return "access".equals(parseClaims(token).get("typ", String.class));
    }

    public boolean isRefreshToken(String token) {
        return "refresh".equals(parseClaims(token).get("typ", String.class));
    }

    @SuppressWarnings("unchecked")
    public JwtUserPrincipal toPrincipal(String token) {
        Claims claims = parseClaims(token);
        List<String> roles = claims.get("roles", List.class);
        List<String> permissions = claims.get("perms", List.class);
        return new JwtUserPrincipal(
            claims.get("uid", Long.class),
            claims.getSubject(),
            roles == null ? List.of() : roles,
            permissions == null ? List.of() : permissions
        );
    }

    public Map<String, Object> parseRefreshInfo(String token) {
        Claims claims = parseClaims(token);
        return Map.of(
            "uid", claims.get("uid", Long.class),
            "username", claims.getSubject()
        );
    }

    private SecretKey secretKey() {
        byte[] bytes = properties.getSecret().getBytes(StandardCharsets.UTF_8);
        return Keys.hmacShaKeyFor(bytes);
    }
}

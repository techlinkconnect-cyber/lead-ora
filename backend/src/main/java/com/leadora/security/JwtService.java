package com.leadora.security;

import com.leadora.domain.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {
    private final SecretKey key;
    private final Duration expiry;

    public JwtService(@Value("${leadora.jwt.secret}") String secret,
                      @Value("${leadora.jwt.expiry-minutes}") long expiryMinutes) {
        if (secret.length() < 32) {
            throw new IllegalStateException("leadora.jwt.secret must be at least 32 characters");
        }
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expiry = Duration.ofMinutes(expiryMinutes);
    }

    public String generate(User user) {
        Date now = new Date();
        return Jwts.builder()
                .subject(user.getId().toString())
                .claim("org", user.getOrganizationId().toString())
                .claim("role", user.getRole().name())
                .claim("ver", user.getAuthVersion())
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expiry.toMillis()))
                .signWith(key)
                .compact();
    }

    public AuthUser parse(String token) {
        Claims c = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
        Integer version = c.get("ver", Integer.class);
        return new AuthUser(UUID.fromString(c.getSubject()), UUID.fromString(c.get("org", String.class)),
                c.get("role", String.class), version == null ? -1 : version);
    }
}

package org.example.authservice.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import lombok.RequiredArgsConstructor;
import org.example.authservice.entity.Role;
import org.example.authservice.entity.User;
import org.example.authservice.utils.KeyProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Date;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class JWTService {
    @Value("${jwt.accessExpirationSeconds:900}")
    private long accessExpirationSeconds;

    @Value("${jwt.refreshExpirationSeconds:86400}")
    private long refreshExpirationSeconds;

    private final KeyProvider keyProvider;

    public String generateAccessToken(User user) {
        Instant now = Instant.now();
        Instant exp = now.plusSeconds(accessExpirationSeconds);

        return Jwts.builder()
                .header().add("kid", keyProvider.getKid())
                .and()
                .subject(user.getId().toString())
                .issuer("https://authService")
                .audience().add("resource-server")
                .and()
                .claim("roles", user.getRoles().stream()
                        .map(Role::getName)
                        .collect(Collectors.toList()))
                .issuedAt(Date.from(now))
                .expiration(Date.from(exp))
                .signWith(keyProvider.getDefaultPrivateKey(), Jwts.SIG.RS256)
                .compact();
    }

    public String generateRefreshToken(User user) {
        Instant now = Instant.now();
        Instant exp = now.plusSeconds(refreshExpirationSeconds);

        return Jwts.builder()
                .header().add("kid", keyProvider.getKid())
                .and()
                .subject(user.getId().toString())
                .issuer("https://authService")
                .issuedAt(Date.from(now))
                .expiration(Date.from(exp))
                .signWith(keyProvider.getDefaultPrivateKey(), Jwts.SIG.RS256)
                .compact();
    }

    public Claims parseToken(String token) {
        Jws<Claims> jws = Jwts.parser()
                .verifyWith(keyProvider.getDefaultPublicKey())
                .build()
                .parseSignedClaims(token);

        return jws.getPayload();
    }

    public Date expirationDate(String token) {
        return parseToken(token).getExpiration();
    }

    public boolean validateToken(String token, User user) {
        try {
            Claims claims = parseToken(token);
            boolean sameSub = user.getId().toString().equals(claims.getSubject());
            boolean notExpired = claims.getExpiration().after(Date.from(Instant.now()));
            boolean issuerOk = "https://authService".equals(claims.getIssuer());
            return sameSub && notExpired && issuerOk;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    public String extractUserId(String token) {
        return parseToken(token).getSubject();
    }
}

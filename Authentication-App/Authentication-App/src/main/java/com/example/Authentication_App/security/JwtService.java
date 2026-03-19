package com.example.Authentication_App.security;

import com.example.Authentication_App.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import lombok.Getter;
import lombok.Setter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@Getter
@Setter
public class JwtService {

    private final SecretKey secretKey;
    private final long accessTtlSeconds;
    private final long refreshTtlSeconds;
    private final String issuer;

    public JwtService(
                      @Value("${security.jwt.secret}") String secert,
                      @Value("${security.jwt.access-ttl-seconds}") long accessTtlSeconds,
                      @Value("${security.jwt.refresh-ttl-seconds}") long refreshTtlSeconds,
                      @Value("${security.jwt.issuer}") String issuer) {

        if(secert == null || secert.length()<64){
            throw new IllegalArgumentException("Invalid JWT secret key.");
        }

        this.secretKey = Keys.hmacShaKeyFor(secert.getBytes(StandardCharsets.UTF_8));
        this.accessTtlSeconds = accessTtlSeconds;
        this.refreshTtlSeconds = refreshTtlSeconds;
        this.issuer = issuer;
    }

    //generate access token
    public String generateAccessToken(User user) {
        Instant now = Instant.now();
        List<String> roles =user.getRoles()==null ? List.of(): user.getRoles().stream().map(role -> role.getName()).toList();
        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .claims(Map.of(
                        "email",user.getEmail(),
                        "roles", roles,
                        "typ","access"
                ))
                .subject(user.getId().toString())
                .issuer(issuer)
                .issuedAt(java.util.Date.from(now))
                .expiration(java.util.Date.from(now.plusSeconds(accessTtlSeconds)))
                .signWith(secretKey, SignatureAlgorithm.HS512)
                .compact();
    }

    //Generate refresh token
    public String generateRefreshToken(User user, String jti) {
        Instant now = Instant.now();
        return Jwts.builder()
                .id(jti)
                .subject(user.getId().toString())
                .issuer(issuer)
                .issuedAt(java.util.Date.from(now))
                .expiration(java.util.Date.from(now.plusSeconds(refreshTtlSeconds)))
                .claims(Map.of(
                        "typ","refresh"
                ))
                .signWith(secretKey, SignatureAlgorithm.HS512)
                .compact();
    }

    //parse the token
    public Jws<Claims> parseToken(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(secretKey)
                    .build()
                    .parseSignedClaims(token);
        }catch (Exception e) {
            throw new IllegalArgumentException("Invalid JWT token.", e);
        }
    }

    //access token validation
    public boolean validateAccessToken(String token) {
        Claims claims = parseToken(token).getPayload();
        return "access".equals(claims.get("typ"));
    }

    public boolean isRefreshToken(String token) {
        Claims claims = parseToken(token).getPayload();
        return "refresh".equals(claims.get("typ"));
    }

    public UUID getUserId(String token) {
        Claims claims = parseToken(token).getPayload();
        return UUID.fromString(claims.getSubject());
    }

    public String getJti(String token) {
        Claims claims = parseToken(token).getPayload();
        return claims.getId();
    }

    public List<String> getRoles(String token) {
        Claims claims = parseToken(token).getPayload();
        return claims.get("roles", List.class);
    }

    public String getEmail(String token) {
        Claims claims = parseToken(token).getPayload();
        return claims.get("email", String.class);
    }


}

package com.library.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * JWT utility — updated for jjwt 0.12.x (Spring Boot 4 / Java 25).
 *
 * Key API changes vs 0.11.x:
 *  - Jwts.parserBuilder()  →  Jwts.parser()
 *  - SignatureAlgorithm.HS256  →  Jwts.SIG.HS256
 *  - Keys.hmacShaKeyFor(bytes) still works, now returns SecretKey directly
 */
@Component
@Slf4j
public class JwtUtil {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration}")
    private long expiration;

    // --- Derive a strong SecretKey from the configured secret string ---
    private SecretKey signingKey() {
        return Keys.hmacShaKeyFor(secret.getBytes());
    }

    // --- Generate a signed JWT for the given UserDetails ---
    public String generateToken(UserDetails userDetails) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("roles", userDetails.getAuthorities().toString());
        return buildToken(claims, userDetails.getUsername());
    }

    private String buildToken(Map<String, Object> claims, String subject) {
        return Jwts.builder()
                .claims(claims)                              // jjwt 0.12 — replaces setClaims()
                .subject(subject)                            // jjwt 0.12 — replaces setSubject()
                .issuedAt(new Date())                        // jjwt 0.12 — replaces setIssuedAt()
                .expiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(signingKey(), Jwts.SIG.HS256)      // jjwt 0.12 — Jwts.SIG replaces SignatureAlgorithm
                .compact();
    }

    // --- Extract username (subject) from token ---
    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    // --- Extract expiry from token ---
    public Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    public <T> T extractClaim(String token, Function<Claims, T> resolver) {
        return resolver.apply(extractAllClaims(token));
    }

    private Claims extractAllClaims(String token) {
        return Jwts.parser()                                 // jjwt 0.12 — replaces parserBuilder()
                .verifyWith(signingKey())                    // jjwt 0.12 — replaces setSigningKey()
                .build()
                .parseSignedClaims(token)                   // jjwt 0.12 — replaces parseClaimsJws()
                .getPayload();
    }

    // --- Validate token against the user and check expiry ---
    public boolean isTokenValid(String token, UserDetails userDetails) {
        try {
            String username = extractUsername(token);
            return username.equals(userDetails.getUsername()) && !isTokenExpired(token);
        } catch (JwtException | IllegalArgumentException e) {
            log.warn("Invalid JWT token: {}", e.getMessage());
            return false;
        }
    }

    private boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }
}

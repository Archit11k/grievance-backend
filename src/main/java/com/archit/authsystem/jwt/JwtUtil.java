package com.archit.authsystem.jwt;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;
import io.jsonwebtoken.Claims;
import org.springframework.beans.factory.annotation.Value;
@Component
public class JwtUtil {

//    private final SecretKey SECRET_KEY =
//            Keys.hmacShaKeyFor(
//                    "mysecretkeymysecretkeymysecretkey123456".getBytes()
//            );
@Value("${jwt.secret}")
private String secret;

    private SecretKey getSecretKey() {
        return Keys.hmacShaKeyFor(secret.getBytes());
    }

    public String generateToken(String email) {

        return Jwts.builder()
                .subject(email)
                .issuedAt(new Date())
                .expiration(
                        new Date(
                                System.currentTimeMillis()
                                        + 1000 * 60 * 60
                        )
                )
                .signWith(getSecretKey())
                .compact();
    }
    public String extractEmail(String token) {

        Claims claims =
                Jwts.parser()
                        .verifyWith(getSecretKey())
                        .build()
                        .parseSignedClaims(token)
                        .getPayload();

        return claims.getSubject();
    }
    public boolean validateToken(String token,
                                 String email) {

        String extractedEmail =
                extractEmail(token);

        return extractedEmail.equals(email);
    }
}
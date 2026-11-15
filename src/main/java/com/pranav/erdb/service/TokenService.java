package com.pranav.erdb.service;

import com.pranav.erdb.configs.TokenConfig;
import com.pranav.erdb.dto.auth.JwtTokenPair;
import com.pranav.erdb.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.UUID;

@Slf4j
@Service
public class TokenService {

    @Autowired
    private TokenConfig tokenConfig;

    public JwtTokenPair generateJwtPair(User user) {
        Date now = new Date();
        Date accessExpiration = new Date(now.getTime() + tokenConfig.getAccessTokenExpirationMs());
        Date refreshExpiration = new Date(now.getTime() + tokenConfig.getRefreshTokenExpirationMs());

        String accessToken = Jwts.builder()
                .subject(user.getId())
                .claim("email", user.getEmail())
                .issuedAt(now)
                .expiration(accessExpiration)
                .signWith(tokenConfig.getAccessSecret())
                .compact();

        String refreshToken = Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject(user.getId())
                .issuedAt(now)
                .expiration(refreshExpiration)
                .signWith(tokenConfig.getRefreshSecret())
                .compact();

        return JwtTokenPair.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .build();
    }

    public String validateAccessToken(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(tokenConfig.getAccessSecret())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return claims.getSubject();
        } catch (JwtException e) {
            log.error("Invalid access token: {}", e.getMessage());
            return null;
        }
    }

    public String validateRefreshToken(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(tokenConfig.getRefreshSecret())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return claims.getSubject();
        } catch (JwtException e) {
            log.error("Invalid refresh token: {}", e.getMessage());
            return null;
        }
    }
}

package com.pranav.erdb.configs;

import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

@Configuration
@Getter
public class TokenConfig {
    @Value("${jwt.token.access.secret}")
    private String accessSecretString;

    @Value("${jwt.token.refresh.secret}")
    private String refreshSecretString;

    private SecretKey accessSecret;
    private SecretKey refreshSecret;
    private final long accessTokenExpirationMs = 15 * 60 * 1000; // 15 minutes
    private final long refreshTokenExpirationMs = 7 * 24 * 60 * 60 * 1000; // 7 days

    @PostConstruct
    public void init() {
        this.accessSecret = Keys.hmacShaKeyFor(accessSecretString.getBytes(StandardCharsets.UTF_8));
        this.refreshSecret = Keys.hmacShaKeyFor(refreshSecretString.getBytes(StandardCharsets.UTF_8));
    }
}

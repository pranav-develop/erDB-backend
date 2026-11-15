package com.pranav.erdb.cache;

import com.pranav.erdb.configs.TokenConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
public class TokenCache {

    private static final String INVALIDATED_REFRESH_PREFIX = "auth:token:refresh:invalidated:";

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    @Autowired
    private TokenConfig tokenConfig;

    public void invalidateRefreshToken(String token) {
        String key = INVALIDATED_REFRESH_PREFIX + token;
        long ttlMs = tokenConfig.getRefreshTokenExpirationMs();
        redisTemplate.opsForValue().set(key, "1", ttlMs, TimeUnit.MILLISECONDS);
    }

    public boolean isRefreshTokenInvalidated(String token) {
        return redisTemplate.hasKey(INVALIDATED_REFRESH_PREFIX + token);
    }
}

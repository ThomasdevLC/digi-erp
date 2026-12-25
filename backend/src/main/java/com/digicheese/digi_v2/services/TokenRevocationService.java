package com.digicheese.digi_v2.services;

import java.time.Duration;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class TokenRevocationService {

    private static final Logger logger = LoggerFactory.getLogger(TokenRevocationService.class);

    private static final String KEY_PREFIX = "revoked-token:";

    private final StringRedisTemplate redisTemplate;
    private final JwtService jwtService;

    public TokenRevocationService(StringRedisTemplate redisTemplate, JwtService jwtService) {
        this.redisTemplate = redisTemplate;
        this.jwtService = jwtService;
    }

    public void revoke(String token) {
        Duration remainingValidity = Duration.between(
                Instant.now(), jwtService.extractExpiration(token).toInstant());

        if (remainingValidity.isNegative() || remainingValidity.isZero()) {
            return;
        }

        redisTemplate.opsForValue().set(keyFor(token), "", remainingValidity);
    }

    public boolean isRevoked(String token) {
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(keyFor(token)));
        } catch (Exception exception) {
            logger.error("Redis injoignable, le jeton est refuse par precaution", exception);
            return true;
        }
    }

    private String keyFor(String token) {
        return KEY_PREFIX + jwtService.extractTokenId(token);
    }
}

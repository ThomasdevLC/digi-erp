package com.digicheese.digi_v2.services;

import java.time.Duration;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class TokenRevocationService implements ITokenRevocationService {

    private static final Logger logger = LoggerFactory.getLogger(TokenRevocationService.class);

    private static final String KEY_PREFIX = "revoked-token:";

    private final StringRedisTemplate redisTemplate;
    private final IJwtService jwtService;

    public TokenRevocationService(StringRedisTemplate redisTemplate, IJwtService jwtService) {
        this.redisTemplate = redisTemplate;
        this.jwtService = jwtService;
    }

    @Override
    public void revoke(String token) {
        Duration remainingValidity = Duration.between(
                Instant.now(), jwtService.extractExpiration(token).toInstant());

        if (remainingValidity.isNegative() || remainingValidity.isZero()) {
            return;
        }

        redisTemplate.opsForValue().set(keyFor(token), "", remainingValidity);
    }

    @Override
    public boolean isRevoked(String token) {
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(keyFor(token)));
        } catch (Exception exception) {
            logger.error("Redis injoignable, le jeton est refusé par précaution", exception);
            return true;
        }
    }

    private String keyFor(String token) {
        return KEY_PREFIX + jwtService.extractTokenId(token);
    }
}

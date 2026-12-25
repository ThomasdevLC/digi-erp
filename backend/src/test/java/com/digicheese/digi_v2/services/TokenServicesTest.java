package com.digicheese.digi_v2.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.digicheese.digi_v2.models.User;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.security.SignatureException;
import java.time.Duration;
import java.util.Base64;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class TokenServicesTest {

    private static final Duration VALIDITY = Duration.ofHours(1);

    private final User user = new User(1, "Red", "John", "hash", "john@example.com");

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private JwtService jwtService;
    private TokenRevocationService tokenRevocationService;

    @BeforeEach
    void createServices() {
        jwtService = jwtService("a-dummy-signing-key-for-unit-tests", VALIDITY);
        tokenRevocationService = new TokenRevocationService(redisTemplate, jwtService);
    }

    @Test
    void generatesATokenValidForItsUserOnly() {
        String token = jwtService.generateToken(user);

        assertThat(jwtService.extractUsername(token)).isEqualTo("john@example.com");
        assertThat(jwtService.extractTokenId(token)).isNotBlank();
        assertThat(jwtService.isTokenValid(token, user)).isTrue();
        assertThat(jwtService.isTokenValid(token, new User(2, "Black", "Anna", "hash", "anna@example.com")))
                .isFalse();
    }

    @Test
    void refusesTokensIssuedBeforeAnInvalidationOrToAnotherAccountWithTheSameEmail() {
        String token = jwtService.generateToken(user);

        assertThat(jwtService.isTokenValid(token, new User(2, "Red", "John", "hash", "john@example.com")))
                .isFalse();
        user.invalidateTokens();
        assertThat(jwtService.isTokenValid(token, user)).isFalse();
        assertThat(jwtService.isTokenValid(jwtService.generateToken(user), user))
                .isTrue();
    }

    @Test
    void refusesAnExpiredTokenOrAnotherSignature() {
        String expired = jwtService("a-dummy-signing-key-for-unit-tests", VALIDITY.negated())
                .generateToken(user);
        String forged =
                jwtService("another-dummy-signing-key-for-tests", VALIDITY).generateToken(user);

        assertThatThrownBy(() -> jwtService.extractUsername(expired)).isInstanceOf(ExpiredJwtException.class);
        assertThatThrownBy(() -> jwtService.extractUsername(forged)).isInstanceOf(SignatureException.class);
    }

    @Test
    void revokesATokenUntilItExpires() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);

        tokenRevocationService.revoke(jwtService.generateToken(user));

        verify(valueOperations)
                .set(
                        startsWith("revoked-token:"),
                        eq(""),
                        argThat((Duration ttl) ->
                                ttl.compareTo(VALIDITY) <= 0 && ttl.compareTo(VALIDITY.minusMinutes(1)) > 0));
    }

    @Test
    void considersATokenRevokedWhenRedisIsDown() {
        when(redisTemplate.hasKey(any())).thenThrow(new RedisConnectionFailureException("down"));

        assertThat(tokenRevocationService.isRevoked(jwtService.generateToken(user)))
                .isTrue();
    }

    private static JwtService jwtService(String key, Duration validity) {
        JwtService service = new JwtService();
        ReflectionTestUtils.setField(service, "secretKey", Base64.getEncoder().encodeToString(key.getBytes()));
        ReflectionTestUtils.setField(service, "expirationTime", validity.toMillis());
        return service;
    }
}

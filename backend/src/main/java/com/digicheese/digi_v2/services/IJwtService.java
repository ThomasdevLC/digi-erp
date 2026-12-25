package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.models.User;
import java.util.Date;

public interface IJwtService {

    String generateToken(User user);

    boolean isTokenValid(String token, User user);

    String extractUsername(String token);

    String extractTokenId(String token);

    Date extractExpiration(String token);

    long getExpirationTime();
}

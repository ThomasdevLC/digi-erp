package com.digicheese.digi_v2.services;

import java.util.Date;
import org.springframework.security.core.userdetails.UserDetails;

public interface IJwtService {

    String generateToken(UserDetails userDetails);

    boolean isTokenValid(String token, UserDetails userDetails);

    String extractUsername(String token);

    String extractTokenId(String token);

    Date extractExpiration(String token);

    long getExpirationTime();
}

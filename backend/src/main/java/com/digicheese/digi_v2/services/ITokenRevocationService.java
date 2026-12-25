package com.digicheese.digi_v2.services;

public interface ITokenRevocationService {

    void revoke(String token);

    boolean isRevoked(String token);
}

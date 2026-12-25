package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.LoginRequestDTO;
import com.digicheese.digi_v2.dtos.LoginResponseDTO;

public interface IAuthenticationService {

    LoginResponseDTO login(LoginRequestDTO loginRequest);

    void logout(String authorizationHeader);
}

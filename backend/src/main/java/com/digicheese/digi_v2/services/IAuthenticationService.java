package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.LoginRequestDTO;
import com.digicheese.digi_v2.dtos.LoginResponseDTO;
import com.digicheese.digi_v2.dtos.UserDTO;

public interface IAuthenticationService {

    LoginResponseDTO login(LoginRequestDTO loginRequest);

    UserDTO getProfile(String email);

    void logout(String authorizationHeader);
}

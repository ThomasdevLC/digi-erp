package com.digicheese.digi_v2.controllers;

import com.digicheese.digi_v2.dtos.LoginRequestDTO;
import com.digicheese.digi_v2.dtos.LoginResponseDTO;
import com.digicheese.digi_v2.services.IAuthenticationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for login and logout, available on /auth without prior authentication.
 */
@RestController
@RequestMapping("/auth")
public class AuthenticationController implements AuthenticationControllerSwaggerDoc {

    private final IAuthenticationService authenticationService;

    public AuthenticationController(IAuthenticationService authenticationService) {
        this.authenticationService = authenticationService;
    }

    /**
     * Logs a user in.
     *
     * @param loginRequest email and password
     * @return the token to send with the next requests and its validity in milliseconds
     */
    @Override
    @PostMapping("/login")
    public ResponseEntity<LoginResponseDTO> login(@Valid @RequestBody LoginRequestDTO loginRequest) {
        return ResponseEntity.ok(authenticationService.login(loginRequest));
    }

    /**
     * Logs a user out by revoking the token of the request.
     *
     * @param authorizationHeader header holding the token
     * @return an empty response
     */
    @Override
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader) {
        authenticationService.logout(authorizationHeader);
        return ResponseEntity.noContent().build();
    }
}

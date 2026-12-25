package com.digicheese.digi_v2.controllers;

import com.digicheese.digi_v2.dtos.LoginRequestDTO;
import com.digicheese.digi_v2.dtos.LoginResponseDTO;
import com.digicheese.digi_v2.dtos.UserDTO;
import com.digicheese.digi_v2.services.IAuthenticationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for login, logout and the current user, available on /auth.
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
     * Returns the profile of the logged in user.
     *
     * @param authentication authentication of the request
     * @return the current user with its roles
     */
    @Override
    @GetMapping("/me")
    public UserDTO getProfile(Authentication authentication) {
        return authenticationService.getProfile(authentication.getName());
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

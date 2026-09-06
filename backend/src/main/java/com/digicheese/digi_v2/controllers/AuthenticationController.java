package com.digicheese.digi_v2.controllers;

import com.digicheese.digi_v2.dtos.LoginRequestDTO;
import com.digicheese.digi_v2.dtos.LoginResponseDTO;
import com.digicheese.digi_v2.models.User;
import com.digicheese.digi_v2.services.AuthenticationService;
import com.digicheese.digi_v2.services.JwtService;
import com.digicheese.digi_v2.services.TokenRevocationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthenticationController {

    private static final String BEARER_PREFIX = "Bearer ";

    private final AuthenticationService authenticationService;
    private final JwtService jwtService;
    private final TokenRevocationService tokenRevocationService;

    public AuthenticationController(AuthenticationService authenticationService,
                                    JwtService jwtService,
                                    TokenRevocationService tokenRevocationService) {
        this.authenticationService = authenticationService;
        this.jwtService = jwtService;
        this.tokenRevocationService = tokenRevocationService;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponseDTO> login(@Valid @RequestBody LoginRequestDTO loginRequest) {
        User authenticatedUser = authenticationService.authenticate(loginRequest);
        String token = jwtService.generateToken(authenticatedUser);

        return ResponseEntity.ok(new LoginResponseDTO(token, jwtService.getExpirationTime()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestHeader(value = "Authorization", required = false) String authorizationHeader) {
        if (authorizationHeader != null && authorizationHeader.startsWith(BEARER_PREFIX)) {
            tokenRevocationService.revoke(authorizationHeader.substring(BEARER_PREFIX.length()));
        }

        return ResponseEntity.noContent().build();
    }
}

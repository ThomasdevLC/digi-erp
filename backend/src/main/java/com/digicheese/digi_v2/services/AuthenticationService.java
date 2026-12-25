package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.LoginRequestDTO;
import com.digicheese.digi_v2.dtos.LoginResponseDTO;
import com.digicheese.digi_v2.dtos.UserDTO;
import com.digicheese.digi_v2.mappers.UserMapper;
import com.digicheese.digi_v2.models.User;
import com.digicheese.digi_v2.repositories.UserRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class AuthenticationService implements IAuthenticationService {

    private static final String BEARER_PREFIX = "Bearer ";

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final IJwtService jwtService;
    private final ITokenRevocationService tokenRevocationService;

    public AuthenticationService(
            AuthenticationManager authenticationManager,
            UserRepository userRepository,
            IJwtService jwtService,
            ITokenRevocationService tokenRevocationService) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.jwtService = jwtService;
        this.tokenRevocationService = tokenRevocationService;
    }

    @Override
    public LoginResponseDTO login(LoginRequestDTO loginRequest) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(loginRequest.getEmail(), loginRequest.getPassword()));

        User user = userRepository
                .findByEmail(User.normalizeEmail(loginRequest.getEmail()))
                .orElseThrow(() -> new UsernameNotFoundException("Utilisateur non reconnu"));

        return new LoginResponseDTO(jwtService.generateToken(user), jwtService.getExpirationTime());
    }

    @Override
    public UserDTO getProfile(String email) {
        return userRepository
                .findByEmail(email)
                .map(UserMapper::toDTO)
                .orElseThrow(() -> new UsernameNotFoundException("Utilisateur non reconnu"));
    }

    @Override
    public void logout(String authorizationHeader) {
        if (authorizationHeader != null && authorizationHeader.startsWith(BEARER_PREFIX)) {
            tokenRevocationService.revoke(authorizationHeader.substring(BEARER_PREFIX.length()));
        }
    }
}

package com.digicheese.digi_v2.controllers;

import com.digicheese.digi_v2.dtos.LoginRequestDTO;
import com.digicheese.digi_v2.dtos.LoginResponseDTO;
import com.digicheese.digi_v2.dtos.UserDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;

@Tag(name = "Authentification", description = "Connexion et déconnexion")
public interface AuthenticationControllerSwaggerDoc {

    @SecurityRequirements
    @Operation(summary = "Connecte un utilisateur et retourne son jeton")
    @ApiResponse(responseCode = "200", description = "Connexion réussie")
    @ApiResponse(responseCode = "400", description = "Requête invalide")
    @ApiResponse(responseCode = "401", description = "Identifiants invalides")
    ResponseEntity<LoginResponseDTO> login(LoginRequestDTO loginRequest);

    @Operation(summary = "Retourne le profil de l'utilisateur connecté, avec ses rôles")
    @ApiResponse(responseCode = "200", description = "Profil de l'utilisateur connecté")
    @ApiResponse(responseCode = "401", description = "Authentification requise")
    UserDTO getProfile(@Parameter(hidden = true) Authentication authentication);

    @Operation(summary = "Déconnecte l'utilisateur et invalide son jeton")
    @ApiResponse(responseCode = "204", description = "Déconnexion réussie", content = @Content)
    @ApiResponse(responseCode = "401", description = "Jeton invalide ou expiré")
    ResponseEntity<Void> logout(@Parameter(hidden = true) String authorizationHeader);
}

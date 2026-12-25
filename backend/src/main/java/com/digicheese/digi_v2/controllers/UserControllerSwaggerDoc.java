package com.digicheese.digi_v2.controllers;

import com.digicheese.digi_v2.dtos.UserCreateDTO;
import com.digicheese.digi_v2.dtos.UserDTO;
import com.digicheese.digi_v2.dtos.UserUpdateDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.ResponseEntity;

@Tag(name = "Utilisateurs", description = "Gestion des comptes utilisateurs")
@ApiResponse(responseCode = "401", description = "Authentification requise")
@ApiResponse(responseCode = "403", description = "Accès refusé")
public interface UserControllerSwaggerDoc {

    @Operation(summary = "Retourne tous les utilisateurs")
    @ApiResponse(responseCode = "200", description = "Liste des utilisateurs")
    List<UserDTO> getUsers();

    @Operation(summary = "Retourne un utilisateur à partir de son identifiant")
    @ApiResponse(responseCode = "200", description = "Utilisateur trouvé")
    @ApiResponse(responseCode = "404", description = "Utilisateur introuvable")
    UserDTO getById(@Parameter(description = "Identifiant de l'utilisateur", example = "1") Integer id);

    @Operation(summary = "Retourne un utilisateur à partir de son email")
    @ApiResponse(responseCode = "200", description = "Utilisateur trouvé")
    @ApiResponse(responseCode = "404", description = "Utilisateur introuvable")
    UserDTO getByEmail(@Parameter(description = "Email de l'utilisateur", example = "anna@test.com") String email);

    @Operation(summary = "Crée un utilisateur")
    @ApiResponse(responseCode = "201", description = "Utilisateur créé")
    @ApiResponse(responseCode = "400", description = "Requête invalide")
    @ApiResponse(responseCode = "409", description = "Email déjà utilisé")
    @ApiResponse(responseCode = "422", description = "Rôle inconnu")
    UserDTO createUser(UserCreateDTO dto);

    @Operation(summary = "Modifie un utilisateur, ses rôles et son activation")
    @ApiResponse(responseCode = "200", description = "Utilisateur modifié")
    @ApiResponse(responseCode = "400", description = "Requête invalide")
    @ApiResponse(responseCode = "404", description = "Utilisateur introuvable")
    @ApiResponse(responseCode = "409", description = "Email déjà utilisé ou dernier administrateur actif")
    @ApiResponse(responseCode = "422", description = "Rôle inconnu")
    UserDTO updateUser(
            @Parameter(description = "Identifiant de l'utilisateur", example = "1") Integer id, UserUpdateDTO dto);

    @Operation(summary = "Supprime un utilisateur")
    @ApiResponse(responseCode = "204", description = "Utilisateur supprimé", content = @Content)
    @ApiResponse(responseCode = "404", description = "Utilisateur introuvable")
    @ApiResponse(responseCode = "409", description = "Dernier administrateur actif")
    ResponseEntity<Void> deleteUser(@Parameter(description = "Identifiant de l'utilisateur", example = "1") Integer id);
}

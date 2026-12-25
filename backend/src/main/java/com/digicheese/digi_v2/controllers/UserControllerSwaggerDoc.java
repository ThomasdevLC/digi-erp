package com.digicheese.digi_v2.controllers;

import com.digicheese.digi_v2.dtos.ErrorResponseDTO;
import com.digicheese.digi_v2.dtos.UserCreateDTO;
import com.digicheese.digi_v2.dtos.UserDTO;
import com.digicheese.digi_v2.dtos.UserUpdateDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.ResponseEntity;

@Tag(name = "Utilisateurs", description = "Gestion des comptes utilisateurs")
public interface UserControllerSwaggerDoc {

    @Operation(summary = "Retourne tous les utilisateurs")
    @ApiResponse(
            responseCode = "200",
            description = "Liste des utilisateurs",
            content = @Content(array = @ArraySchema(schema = @Schema(implementation = UserDTO.class))))
    @ApiResponse(
            responseCode = "401",
            description = "Authentification requise",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "403",
            description = "Accès refusé",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    List<UserDTO> getUsers();

    @Operation(summary = "Retourne un utilisateur à partir de son identifiant")
    @ApiResponse(
            responseCode = "200",
            description = "Utilisateur trouvé",
            content = @Content(schema = @Schema(implementation = UserDTO.class)))
    @ApiResponse(
            responseCode = "404",
            description = "Utilisateur introuvable",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "401",
            description = "Authentification requise",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "403",
            description = "Accès refusé",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    UserDTO getById(@Parameter(description = "Identifiant de l'utilisateur", example = "1") Integer id);

    @Operation(summary = "Retourne un utilisateur à partir de son email")
    @ApiResponse(
            responseCode = "200",
            description = "Utilisateur trouvé",
            content = @Content(schema = @Schema(implementation = UserDTO.class)))
    @ApiResponse(
            responseCode = "404",
            description = "Utilisateur introuvable",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "401",
            description = "Authentification requise",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "403",
            description = "Accès refusé",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    UserDTO getByEmail(@Parameter(description = "Email de l'utilisateur", example = "anna@test.com") String email);

    @Operation(summary = "Crée un utilisateur")
    @ApiResponse(
            responseCode = "201",
            description = "Utilisateur créé",
            content = @Content(schema = @Schema(implementation = UserDTO.class)))
    @ApiResponse(
            responseCode = "400",
            description = "Requête invalide",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "409",
            description = "Email déjà utilisé",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "401",
            description = "Authentification requise",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "403",
            description = "Accès refusé",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "422",
            description = "Rôle inconnu",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    UserDTO createUser(UserCreateDTO dto);

    @Operation(summary = "Modifie un utilisateur, ses rôles et son activation")
    @ApiResponse(
            responseCode = "200",
            description = "Utilisateur modifié",
            content = @Content(schema = @Schema(implementation = UserDTO.class)))
    @ApiResponse(
            responseCode = "400",
            description = "Requête invalide",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "404",
            description = "Utilisateur introuvable",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "409",
            description = "Email déjà utilisé ou dernier administrateur actif",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "401",
            description = "Authentification requise",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "403",
            description = "Accès refusé",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "422",
            description = "Rôle inconnu",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    UserDTO updateUser(
            @Parameter(description = "Identifiant de l'utilisateur", example = "1") Integer id, UserUpdateDTO dto);

    @Operation(summary = "Supprime un utilisateur")
    @ApiResponse(responseCode = "204", description = "Utilisateur supprimé", content = @Content)
    @ApiResponse(
            responseCode = "404",
            description = "Utilisateur introuvable",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "401",
            description = "Authentification requise",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "403",
            description = "Accès refusé",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "409",
            description = "Dernier administrateur actif",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    ResponseEntity<Void> deleteUser(@Parameter(description = "Identifiant de l'utilisateur", example = "1") Integer id);
}

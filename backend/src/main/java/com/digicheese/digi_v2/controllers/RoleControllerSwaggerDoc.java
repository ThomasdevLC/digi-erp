package com.digicheese.digi_v2.controllers;

import com.digicheese.digi_v2.dtos.ErrorResponseDTO;
import com.digicheese.digi_v2.dtos.RoleCreateDTO;
import com.digicheese.digi_v2.dtos.RoleDTO;
import com.digicheese.digi_v2.dtos.RoleUpdateDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.ResponseEntity;

@Tag(name = "Rôles", description = "Gestion des rôles")
public interface RoleControllerSwaggerDoc {

    @Operation(summary = "Retourne tous les rôles")
    @ApiResponse(
            responseCode = "200",
            description = "Liste des rôles",
            content = @Content(array = @ArraySchema(schema = @Schema(implementation = RoleDTO.class))))
    @ApiResponse(
            responseCode = "401",
            description = "Authentification requise",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "403",
            description = "Accès refusé",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    List<RoleDTO> getRoles();

    @Operation(summary = "Retourne un rôle à partir de son identifiant")
    @ApiResponse(
            responseCode = "200",
            description = "Rôle trouvé",
            content = @Content(schema = @Schema(implementation = RoleDTO.class)))
    @ApiResponse(
            responseCode = "404",
            description = "Rôle introuvable",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "401",
            description = "Authentification requise",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "403",
            description = "Accès refusé",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    RoleDTO getRoleById(@Parameter(description = "Identifiant du rôle", example = "1") Integer id);

    @Operation(summary = "Retourne un rôle à partir de son libellé")
    @ApiResponse(
            responseCode = "200",
            description = "Rôle trouvé",
            content = @Content(schema = @Schema(implementation = RoleDTO.class)))
    @ApiResponse(
            responseCode = "404",
            description = "Rôle introuvable",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "401",
            description = "Authentification requise",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "403",
            description = "Accès refusé",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    RoleDTO getRoleByLabel(@Parameter(description = "Libellé du rôle", example = "ADMIN") String roleLabel);

    @Operation(summary = "Crée un rôle")
    @ApiResponse(
            responseCode = "201",
            description = "Rôle créé",
            content = @Content(schema = @Schema(implementation = RoleDTO.class)))
    @ApiResponse(
            responseCode = "400",
            description = "Requête invalide",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "409",
            description = "Libellé déjà utilisé",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "401",
            description = "Authentification requise",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "403",
            description = "Accès refusé",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    RoleDTO createRole(RoleCreateDTO dto);

    @Operation(summary = "Modifie un rôle, sauf les rôles système")
    @ApiResponse(
            responseCode = "200",
            description = "Rôle modifié",
            content = @Content(schema = @Schema(implementation = RoleDTO.class)))
    @ApiResponse(
            responseCode = "400",
            description = "Requête invalide",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "404",
            description = "Rôle introuvable",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "409",
            description = "Libellé déjà utilisé ou rôle système",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "401",
            description = "Authentification requise",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "403",
            description = "Accès refusé",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    RoleDTO updateRole(@Parameter(description = "Identifiant du rôle", example = "1") Integer id, RoleUpdateDTO dto);

    @Operation(summary = "Supprime un rôle, sauf les rôles système")
    @ApiResponse(responseCode = "204", description = "Rôle supprimé", content = @Content)
    @ApiResponse(
            responseCode = "404",
            description = "Rôle introuvable",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "409",
            description = "Rôle système ou seul rôle d'un utilisateur",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "401",
            description = "Authentification requise",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "403",
            description = "Accès refusé",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    ResponseEntity<Void> deleteRole(@Parameter(description = "Identifiant du rôle", example = "1") Integer id);
}

package com.digicheese.digi_v2.controllers;

import com.digicheese.digi_v2.dtos.ErrorResponseDTO;
import com.digicheese.digi_v2.dtos.ItemDTO;
import com.digicheese.digi_v2.dtos.ItemInputDTO;
import com.digicheese.digi_v2.dtos.PageDTO;
import com.digicheese.digi_v2.dtos.PageSearchDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;

@Tag(name = "Articles", description = "Gestion des articles")
public interface ItemControllerSwaggerDoc {

    @Operation(summary = "Recherche les articles, page par page")
    @ApiResponse(responseCode = "200", description = "Page de résultats")
    @ApiResponse(
            responseCode = "400",
            description = "Requête invalide",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "401",
            description = "Authentification requise",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "403",
            description = "Accès refusé",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    PageDTO<ItemDTO> search(@ParameterObject PageSearchDTO search);

    @Operation(summary = "Retourne un article à partir de son identifiant")
    @ApiResponse(responseCode = "200", description = "Article trouvé")
    @ApiResponse(
            responseCode = "404",
            description = "Article introuvable",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "401",
            description = "Authentification requise",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "403",
            description = "Accès refusé",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    ItemDTO getById(@Parameter(description = "Identifiant", example = "1") Integer id);

    @Operation(summary = "Crée un article")
    @ApiResponse(responseCode = "201", description = "Article créé")
    @ApiResponse(
            responseCode = "400",
            description = "Requête invalide",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "409",
            description = "Nom déjà utilisé",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "401",
            description = "Authentification requise",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "403",
            description = "Accès refusé",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    ItemDTO create(ItemInputDTO input);

    @Operation(summary = "Modifie un article")
    @ApiResponse(responseCode = "200", description = "Article modifié")
    @ApiResponse(
            responseCode = "400",
            description = "Requête invalide",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "404",
            description = "Article introuvable",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "409",
            description = "Nom déjà utilisé",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "401",
            description = "Authentification requise",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "403",
            description = "Accès refusé",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    ItemDTO update(@Parameter(description = "Identifiant", example = "1") Integer id, ItemInputDTO input);

    @Operation(summary = "Supprime un article")
    @ApiResponse(responseCode = "204", description = "Article supprimé", content = @Content)
    @ApiResponse(
            responseCode = "404",
            description = "Article introuvable",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "409",
            description = "Article utilisé ou encore en stock",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "401",
            description = "Authentification requise",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "403",
            description = "Accès refusé",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    void delete(@Parameter(description = "Identifiant", example = "1") Integer id);
}

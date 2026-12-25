package com.digicheese.digi_v2.controllers;

import com.digicheese.digi_v2.dtos.ErrorResponseDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;

@Tag(name = "Documents", description = "Documents imprimables liés au stock")
public interface DocumentControllerSwaggerDoc {

    @Operation(summary = "Crée l'état des stocks en PDF")
    @ApiResponse(responseCode = "200", description = "Fichier PDF")
    @ApiResponse(
            responseCode = "422",
            description = "Aucun article enregistré",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "401",
            description = "Authentification requise",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "403",
            description = "Accès refusé",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    ResponseEntity<byte[]> createStockReport();

    @Operation(summary = "Crée l'état des stocks en CSV")
    @ApiResponse(responseCode = "200", description = "Fichier CSV")
    @ApiResponse(
            responseCode = "422",
            description = "Aucun article enregistré",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "401",
            description = "Authentification requise",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "403",
            description = "Accès refusé",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    ResponseEntity<byte[]> createStockCsv();

    @Operation(summary = "Crée une feuille de comptage vierge en PDF")
    @ApiResponse(responseCode = "200", description = "Fichier PDF")
    @ApiResponse(
            responseCode = "422",
            description = "Aucun article enregistré",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "401",
            description = "Authentification requise",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "403",
            description = "Accès refusé",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    ResponseEntity<byte[]> createCountingSheet();

    @Operation(summary = "Crée le rapport d'un inventaire en PDF")
    @ApiResponse(responseCode = "200", description = "Fichier PDF")
    @ApiResponse(
            responseCode = "404",
            description = "Inventaire introuvable",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "401",
            description = "Authentification requise",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "403",
            description = "Accès refusé",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    ResponseEntity<byte[]> createInventoryReport(
            @Parameter(description = "Numéro de l'inventaire", example = "1") Integer id);
}

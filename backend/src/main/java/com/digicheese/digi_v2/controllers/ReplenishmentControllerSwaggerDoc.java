package com.digicheese.digi_v2.controllers;

import com.digicheese.digi_v2.dtos.ErrorResponseDTO;
import com.digicheese.digi_v2.dtos.MessageDTO;
import com.digicheese.digi_v2.dtos.RecipientDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;

@Tag(name = "Réapprovisionnement", description = "Message listant les articles en rupture ou sous le seuil d'alerte")
public interface ReplenishmentControllerSwaggerDoc {

    @Operation(summary = "Retourne le message de réapprovisionnement, sans l'envoyer")
    @ApiResponse(responseCode = "200", description = "Aperçu du message")
    @ApiResponse(
            responseCode = "422",
            description = "Aucun article à réapprovisionner",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "401",
            description = "Authentification requise",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "403",
            description = "Accès refusé",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    MessageDTO preview();

    @Operation(summary = "Crée le message en fichier texte")
    @ApiResponse(responseCode = "200", description = "Fichier texte")
    @ApiResponse(
            responseCode = "422",
            description = "Aucun article à réapprovisionner",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "401",
            description = "Authentification requise",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "403",
            description = "Accès refusé",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    ResponseEntity<byte[]> createFile();

    @Operation(summary = "Envoie le message à l'adresse saisie")
    @ApiResponse(responseCode = "200", description = "Message envoyé")
    @ApiResponse(
            responseCode = "400",
            description = "Requête invalide",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "422",
            description = "Aucun article à réapprovisionner",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "503",
            description = "Envoi désactivé ou serveur d'emails injoignable",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "401",
            description = "Authentification requise",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "403",
            description = "Accès refusé",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    MessageDTO send(RecipientDTO recipient);
}

package com.digicheese.digi_v2.controllers;

import com.digicheese.digi_v2.dtos.MessageDTO;
import com.digicheese.digi_v2.models.CommunicationType;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;

@Tag(name = "Communication client", description = "Messages et documents d'une commande")
@ApiResponse(responseCode = "401", description = "Authentification requise")
@ApiResponse(responseCode = "403", description = "Accès refusé")
public interface OrderCommunicationControllerSwaggerDoc {

    @Operation(summary = "Retourne le message destiné au client, sans l'envoyer")
    @ApiResponse(responseCode = "200", description = "Aperçu du message")
    @ApiResponse(responseCode = "400", description = "Requête invalide")
    @ApiResponse(responseCode = "404", description = "Commande introuvable")
    @ApiResponse(responseCode = "409", description = "Statut de la commande incompatible")
    MessageDTO preview(
            @Parameter(description = "Numéro de la commande", example = "1") Integer id,
            @Parameter(
                            description = "Type de message",
                            schema = @Schema(allowableValues = {"confirmation", "avis-expedition"}))
                    CommunicationType type);

    @Operation(summary = "Envoie le message à l'adresse email du client")
    @ApiResponse(responseCode = "200", description = "Message envoyé")
    @ApiResponse(responseCode = "400", description = "Requête invalide")
    @ApiResponse(responseCode = "404", description = "Commande introuvable")
    @ApiResponse(responseCode = "409", description = "Statut de la commande incompatible")
    @ApiResponse(responseCode = "422", description = "Client sans adresse email")
    @ApiResponse(responseCode = "503", description = "Envoi désactivé ou serveur d'emails injoignable")
    MessageDTO send(
            @Parameter(description = "Numéro de la commande", example = "1") Integer id,
            @Parameter(
                            description = "Type de message",
                            schema = @Schema(allowableValues = {"confirmation", "avis-expedition"}))
                    CommunicationType type);

    @Operation(summary = "Crée le courrier PDF équivalent au message")
    @ApiResponse(responseCode = "200", description = "Fichier PDF")
    @ApiResponse(responseCode = "400", description = "Requête invalide")
    @ApiResponse(responseCode = "404", description = "Commande introuvable")
    @ApiResponse(responseCode = "409", description = "Statut de la commande incompatible")
    ResponseEntity<byte[]> createLetter(
            @Parameter(description = "Numéro de la commande", example = "1") Integer id,
            @Parameter(
                            description = "Type de message",
                            schema = @Schema(allowableValues = {"confirmation", "avis-expedition"}))
                    CommunicationType type);

    @Operation(summary = "Crée le bon de préparation d'une commande en PDF")
    @ApiResponse(responseCode = "200", description = "Fichier PDF")
    @ApiResponse(responseCode = "404", description = "Commande introuvable")
    @ApiResponse(responseCode = "409", description = "Statut de la commande incompatible")
    ResponseEntity<byte[]> createPreparationSlip(
            @Parameter(description = "Numéro de la commande", example = "1") Integer id);
}

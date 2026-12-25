package com.digicheese.digi_v2.controllers;

import com.digicheese.digi_v2.dtos.ErrorResponseDTO;
import com.digicheese.digi_v2.dtos.HistoryEntryDTO;
import com.digicheese.digi_v2.dtos.OrderCreateDTO;
import com.digicheese.digi_v2.dtos.OrderDTO;
import com.digicheese.digi_v2.dtos.OrderSearchDTO;
import com.digicheese.digi_v2.dtos.OrderSummaryDTO;
import com.digicheese.digi_v2.dtos.OrderUpdateDTO;
import com.digicheese.digi_v2.dtos.PageDTO;
import com.digicheese.digi_v2.dtos.ShipmentDTO;
import com.digicheese.digi_v2.dtos.TrackingNumberDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springdoc.core.annotations.ParameterObject;

@Tag(name = "Commandes", description = "Gestion et suivi des commandes de fidélité")
public interface OrderControllerSwaggerDoc {

    @Operation(summary = "Recherche les commandes, page par page")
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
    PageDTO<OrderSummaryDTO> search(@ParameterObject OrderSearchDTO search);

    @Operation(summary = "Retourne une commande à partir de son numéro")
    @ApiResponse(responseCode = "200", description = "Commande trouvée")
    @ApiResponse(
            responseCode = "404",
            description = "Commande introuvable",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "401",
            description = "Authentification requise",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "403",
            description = "Accès refusé",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    OrderDTO getById(@Parameter(description = "Numéro de la commande", example = "1") Integer id);

    @Operation(summary = "Retourne l'historique d'une commande, du plus récent au plus ancien")
    @ApiResponse(responseCode = "200", description = "Historique de la commande")
    @ApiResponse(
            responseCode = "404",
            description = "Commande introuvable",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "401",
            description = "Authentification requise",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "403",
            description = "Accès refusé",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    List<HistoryEntryDTO> getHistory(@Parameter(description = "Numéro de la commande", example = "1") Integer id);

    @Operation(summary = "Crée une commande en attente, après vérification du stock")
    @ApiResponse(responseCode = "201", description = "Commande créée")
    @ApiResponse(
            responseCode = "400",
            description = "Requête invalide",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "422",
            description = "Stock insuffisant, client, adresse ou article inconnu",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "401",
            description = "Authentification requise",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "403",
            description = "Accès refusé",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    OrderDTO create(OrderCreateDTO input);

    @Operation(summary = "Modifie une commande en attente")
    @ApiResponse(responseCode = "200", description = "Commande modifiée")
    @ApiResponse(
            responseCode = "400",
            description = "Requête invalide",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "404",
            description = "Commande introuvable",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "409",
            description = "Commande déjà en préparation ou expédiée",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "422",
            description = "Stock insuffisant, client, adresse ou article inconnu",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "401",
            description = "Authentification requise",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "403",
            description = "Accès refusé",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    OrderDTO update(@Parameter(description = "Numéro de la commande", example = "1") Integer id, OrderUpdateDTO input);

    @Operation(summary = "Expédie une commande en préparation")
    @ApiResponse(responseCode = "200", description = "Commande expédiée")
    @ApiResponse(
            responseCode = "400",
            description = "Requête invalide",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "404",
            description = "Commande introuvable",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "409",
            description = "Commande en attente ou déjà expédiée",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "401",
            description = "Authentification requise",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "403",
            description = "Accès refusé",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    OrderDTO ship(@Parameter(description = "Numéro de la commande", example = "1") Integer id, ShipmentDTO shipment);

    @Operation(summary = "Enregistre le numéro de suivi d'une commande en préparation ou expédiée")
    @ApiResponse(responseCode = "200", description = "Numéro de suivi enregistré")
    @ApiResponse(
            responseCode = "400",
            description = "Requête invalide",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "404",
            description = "Commande introuvable",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "409",
            description = "Commande encore en attente",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "401",
            description = "Authentification requise",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @ApiResponse(
            responseCode = "403",
            description = "Accès refusé",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    OrderDTO setTrackingNumber(
            @Parameter(description = "Numéro de la commande", example = "1") Integer id, TrackingNumberDTO input);
}

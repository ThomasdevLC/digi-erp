package com.digicheese.digi_v2.controllers;

import com.digicheese.digi_v2.dtos.OrderDTO;
import com.digicheese.digi_v2.dtos.PackagingChoiceDTO;
import com.digicheese.digi_v2.dtos.PackagingProposalDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "Conditionnement", description = "Choix de l'emballage d'une commande en attente")
@ApiResponse(responseCode = "401", description = "Authentification requise")
@ApiResponse(responseCode = "403", description = "Accès refusé")
public interface OrderPackagingControllerSwaggerDoc {

    @Operation(summary = "Calcule les emballages possibles, sans rien enregistrer")
    @ApiResponse(responseCode = "200", description = "Emballages valides et écartés")
    @ApiResponse(responseCode = "404", description = "Commande introuvable")
    @ApiResponse(responseCode = "409", description = "Commande qui n'est plus en attente")
    @ApiResponse(responseCode = "422", description = "Aucun emballage valide")
    PackagingProposalDTO calculate(@Parameter(description = "Numéro de la commande", example = "1") Integer id);

    @Operation(summary = "Valide un emballage : déduit le stock et passe la commande en préparation")
    @ApiResponse(responseCode = "200", description = "Commande en préparation")
    @ApiResponse(responseCode = "400", description = "Requête invalide")
    @ApiResponse(responseCode = "404", description = "Commande introuvable")
    @ApiResponse(responseCode = "409", description = "Commande qui n'est plus en attente")
    @ApiResponse(
            responseCode = "422",
            description = "Emballage non valide, stock insuffisant ou poids sans tranche de frais")
    OrderDTO validate(
            @Parameter(description = "Numéro de la commande", example = "1") Integer id, PackagingChoiceDTO choice);
}

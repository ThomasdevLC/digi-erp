package com.digicheese.digi_v2.controllers;

import com.digicheese.digi_v2.dtos.InventoryDTO;
import com.digicheese.digi_v2.dtos.InventoryInputDTO;
import com.digicheese.digi_v2.dtos.InventorySummaryDTO;
import com.digicheese.digi_v2.dtos.PageDTO;
import com.digicheese.digi_v2.dtos.PaginationDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;

@Tag(name = "Inventaires", description = "Saisie et consultation des inventaires")
@ApiResponse(responseCode = "401", description = "Authentification requise")
@ApiResponse(responseCode = "403", description = "Accès refusé")
public interface InventoryControllerSwaggerDoc {

    @Operation(summary = "Retourne les inventaires, du plus récent au plus ancien")
    @ApiResponse(responseCode = "200", description = "Page d'inventaires")
    @ApiResponse(responseCode = "400", description = "Requête invalide")
    PageDTO<InventorySummaryDTO> getAll(@ParameterObject PaginationDTO pagination);

    @Operation(summary = "Retourne un inventaire et ses articles comptés")
    @ApiResponse(responseCode = "200", description = "Inventaire")
    @ApiResponse(responseCode = "404", description = "Inventaire introuvable")
    InventoryDTO getById(@Parameter(description = "Numéro de l'inventaire", example = "1") Integer id);

    @Operation(summary = "Enregistre un inventaire et met à jour le stock des articles comptés")
    @ApiResponse(responseCode = "201", description = "Inventaire enregistré")
    @ApiResponse(responseCode = "400", description = "Requête invalide")
    @ApiResponse(responseCode = "409", description = "Stock modifié entre-temps, détail par ligne")
    @ApiResponse(responseCode = "422", description = "Article inconnu ou compté plusieurs fois")
    InventoryDTO create(InventoryInputDTO input);
}

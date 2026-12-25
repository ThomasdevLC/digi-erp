package com.digicheese.digi_v2.controllers;

import com.digicheese.digi_v2.dtos.ParcelStatisticsDTO;
import com.digicheese.digi_v2.dtos.PeriodDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;

@Tag(name = "Statistiques", description = "Commandes et colis traités")
@ApiResponse(responseCode = "401", description = "Authentification requise")
@ApiResponse(responseCode = "403", description = "Accès refusé")
public interface ParcelStatisticsControllerSwaggerDoc {

    @Operation(summary = "Compte les commandes et les colis d'une période de 5 ans maximum")
    @ApiResponse(responseCode = "200", description = "Statistiques de la période")
    @ApiResponse(responseCode = "400", description = "Requête invalide")
    ParcelStatisticsDTO getParcelStatistics(@ParameterObject PeriodDTO period);
}

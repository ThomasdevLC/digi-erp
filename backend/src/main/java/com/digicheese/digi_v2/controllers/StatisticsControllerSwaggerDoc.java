package com.digicheese.digi_v2.controllers;

import com.digicheese.digi_v2.dtos.ActivityDTO;
import com.digicheese.digi_v2.dtos.CurrentStateDTO;
import com.digicheese.digi_v2.dtos.PeriodDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;

@Tag(name = "Indicateurs", description = "Indicateurs métier")
@ApiResponse(responseCode = "401", description = "Authentification requise")
@ApiResponse(responseCode = "403", description = "Accès refusé")
public interface StatisticsControllerSwaggerDoc {

    @Operation(summary = "Calcule l'activité sur une période de 5 ans maximum")
    @ApiResponse(responseCode = "200", description = "Activité de la période")
    @ApiResponse(responseCode = "400", description = "Requête invalide")
    ActivityDTO getActivity(@ParameterObject PeriodDTO period);

    @Operation(summary = "Retourne les commandes à traiter et les articles en rupture")
    @ApiResponse(responseCode = "200", description = "État actuel")
    CurrentStateDTO getCurrentState();
}

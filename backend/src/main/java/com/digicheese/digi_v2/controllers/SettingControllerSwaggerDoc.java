package com.digicheese.digi_v2.controllers;

import com.digicheese.digi_v2.dtos.SettingDTO;
import com.digicheese.digi_v2.dtos.SettingInputDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;

@Tag(name = "Paramètres", description = "Paramètres métier, en liste fermée")
@ApiResponse(responseCode = "401", description = "Authentification requise")
@ApiResponse(responseCode = "403", description = "Accès refusé")
public interface SettingControllerSwaggerDoc {

    @Operation(summary = "Retourne tous les paramètres")
    @ApiResponse(responseCode = "200", description = "Liste des paramètres")
    List<SettingDTO> getAll();

    @Operation(summary = "Modifie la valeur d'un paramètre")
    @ApiResponse(responseCode = "200", description = "Paramètre modifié")
    @ApiResponse(responseCode = "400", description = "Requête invalide")
    @ApiResponse(responseCode = "404", description = "Paramètre introuvable")
    @ApiResponse(responseCode = "422", description = "Valeur hors limites")
    SettingDTO update(
            @Parameter(description = "Code du paramètre", example = "PACKAGING_FILL_RATE") String code,
            SettingInputDTO input);
}

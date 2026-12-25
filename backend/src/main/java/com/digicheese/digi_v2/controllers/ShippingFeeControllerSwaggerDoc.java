package com.digicheese.digi_v2.controllers;

import com.digicheese.digi_v2.dtos.PageDTO;
import com.digicheese.digi_v2.dtos.PageSearchDTO;
import com.digicheese.digi_v2.dtos.ShippingFeeDTO;
import com.digicheese.digi_v2.dtos.ShippingFeeInputDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;

@Tag(name = "Frais d'envoi", description = "Gestion des tranches de frais d'envoi")
@ApiResponse(responseCode = "401", description = "Authentification requise")
@ApiResponse(responseCode = "403", description = "Accès refusé")
public interface ShippingFeeControllerSwaggerDoc {

    @Operation(summary = "Recherche les tranches, page par page")
    @ApiResponse(responseCode = "200", description = "Page de résultats")
    @ApiResponse(responseCode = "400", description = "Requête invalide")
    PageDTO<ShippingFeeDTO> search(@ParameterObject PageSearchDTO search);

    @Operation(summary = "Retourne une tranche à partir de son identifiant")
    @ApiResponse(responseCode = "200", description = "Tranche trouvée")
    @ApiResponse(responseCode = "404", description = "Tranche introuvable")
    ShippingFeeDTO getById(@Parameter(description = "Identifiant", example = "1") Integer id);

    @Operation(summary = "Crée une tranche")
    @ApiResponse(responseCode = "201", description = "Tranche créée")
    @ApiResponse(responseCode = "400", description = "Requête invalide")
    @ApiResponse(responseCode = "409", description = "Poids maximum déjà utilisé")
    ShippingFeeDTO create(ShippingFeeInputDTO input);

    @Operation(summary = "Modifie une tranche")
    @ApiResponse(responseCode = "200", description = "Tranche modifiée")
    @ApiResponse(responseCode = "400", description = "Requête invalide")
    @ApiResponse(responseCode = "404", description = "Tranche introuvable")
    @ApiResponse(responseCode = "409", description = "Poids maximum déjà utilisé")
    ShippingFeeDTO update(@Parameter(description = "Identifiant", example = "1") Integer id, ShippingFeeInputDTO input);

    @Operation(summary = "Supprime une tranche")
    @ApiResponse(responseCode = "204", description = "Tranche supprimée", content = @Content)
    @ApiResponse(responseCode = "404", description = "Tranche introuvable")
    @ApiResponse(responseCode = "409", description = "Tranche utilisée")
    void delete(@Parameter(description = "Identifiant", example = "1") Integer id);

    @Operation(summary = "Retourne la tranche applicable à un poids : la première dont le maximum le couvre")
    @ApiResponse(responseCode = "200", description = "Tranche applicable")
    @ApiResponse(responseCode = "400", description = "Requête invalide")
    @ApiResponse(responseCode = "422", description = "Aucune tranche ne couvre ce poids")
    ShippingFeeDTO getApplicable(@Parameter(description = "Poids total en grammes", example = "750") int weightGrams);
}

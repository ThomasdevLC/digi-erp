package com.digicheese.digi_v2.controllers;

import com.digicheese.digi_v2.dtos.PageDTO;
import com.digicheese.digi_v2.dtos.PageSearchDTO;
import com.digicheese.digi_v2.dtos.TownDTO;
import com.digicheese.digi_v2.dtos.TownInputDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;

@Tag(name = "Communes", description = "Gestion des communes")
@ApiResponse(responseCode = "401", description = "Authentification requise")
@ApiResponse(responseCode = "403", description = "Accès refusé")
public interface TownControllerSwaggerDoc {

    @Operation(summary = "Recherche les communes, page par page")
    @ApiResponse(responseCode = "200", description = "Page de résultats")
    @ApiResponse(responseCode = "400", description = "Requête invalide")
    PageDTO<TownDTO> search(@ParameterObject PageSearchDTO search);

    @Operation(summary = "Retourne une commune à partir de son identifiant")
    @ApiResponse(responseCode = "200", description = "Commune trouvée")
    @ApiResponse(responseCode = "404", description = "Commune introuvable")
    TownDTO getById(@Parameter(description = "Identifiant", example = "1") Integer id);

    @Operation(summary = "Crée une commune")
    @ApiResponse(responseCode = "201", description = "Commune créée")
    @ApiResponse(responseCode = "400", description = "Requête invalide")
    @ApiResponse(responseCode = "409", description = "Commune déjà enregistrée")
    TownDTO create(TownInputDTO input);

    @Operation(summary = "Modifie une commune")
    @ApiResponse(responseCode = "200", description = "Commune modifiée")
    @ApiResponse(responseCode = "400", description = "Requête invalide")
    @ApiResponse(responseCode = "404", description = "Commune introuvable")
    @ApiResponse(responseCode = "409", description = "Commune déjà enregistrée")
    TownDTO update(@Parameter(description = "Identifiant", example = "1") Integer id, TownInputDTO input);

    @Operation(summary = "Supprime une commune")
    @ApiResponse(responseCode = "204", description = "Commune supprimée", content = @Content)
    @ApiResponse(responseCode = "404", description = "Commune introuvable")
    @ApiResponse(responseCode = "409", description = "Commune utilisée par une adresse")
    void delete(@Parameter(description = "Identifiant", example = "1") Integer id);
}

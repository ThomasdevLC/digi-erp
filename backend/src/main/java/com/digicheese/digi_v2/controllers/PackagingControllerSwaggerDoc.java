package com.digicheese.digi_v2.controllers;

import com.digicheese.digi_v2.dtos.PackagingDTO;
import com.digicheese.digi_v2.dtos.PackagingInputDTO;
import com.digicheese.digi_v2.dtos.PageDTO;
import com.digicheese.digi_v2.dtos.PageSearchDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;

@Tag(name = "Emballages", description = "Gestion des emballages")
@ApiResponse(responseCode = "401", description = "Authentification requise")
@ApiResponse(responseCode = "403", description = "Accès refusé")
public interface PackagingControllerSwaggerDoc {

    @Operation(summary = "Recherche les emballages, page par page")
    @ApiResponse(responseCode = "200", description = "Page de résultats")
    @ApiResponse(responseCode = "400", description = "Requête invalide")
    PageDTO<PackagingDTO> search(@ParameterObject PageSearchDTO search);

    @Operation(summary = "Retourne un emballage à partir de son identifiant")
    @ApiResponse(responseCode = "200", description = "Emballage trouvé")
    @ApiResponse(responseCode = "404", description = "Emballage introuvable")
    PackagingDTO getById(@Parameter(description = "Identifiant", example = "1") Integer id);

    @Operation(summary = "Crée un emballage")
    @ApiResponse(responseCode = "201", description = "Emballage créé")
    @ApiResponse(responseCode = "400", description = "Requête invalide")
    @ApiResponse(responseCode = "409", description = "Nom déjà utilisé")
    PackagingDTO create(PackagingInputDTO input);

    @Operation(summary = "Modifie un emballage")
    @ApiResponse(responseCode = "200", description = "Emballage modifié")
    @ApiResponse(responseCode = "400", description = "Requête invalide")
    @ApiResponse(responseCode = "404", description = "Emballage introuvable")
    @ApiResponse(responseCode = "409", description = "Nom déjà utilisé")
    PackagingDTO update(@Parameter(description = "Identifiant", example = "1") Integer id, PackagingInputDTO input);

    @Operation(summary = "Supprime un emballage")
    @ApiResponse(responseCode = "204", description = "Emballage supprimé", content = @Content)
    @ApiResponse(responseCode = "404", description = "Emballage introuvable")
    @ApiResponse(responseCode = "409", description = "Emballage utilisé")
    void delete(@Parameter(description = "Identifiant", example = "1") Integer id);
}

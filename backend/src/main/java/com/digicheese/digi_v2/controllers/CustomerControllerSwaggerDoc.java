package com.digicheese.digi_v2.controllers;

import com.digicheese.digi_v2.dtos.CustomerDTO;
import com.digicheese.digi_v2.dtos.CustomerInputDTO;
import com.digicheese.digi_v2.dtos.CustomerSearchDTO;
import com.digicheese.digi_v2.dtos.CustomerSummaryDTO;
import com.digicheese.digi_v2.dtos.HistoryEntryDTO;
import com.digicheese.digi_v2.dtos.PageDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springdoc.core.annotations.ParameterObject;

@Tag(name = "Clients", description = "Gestion des clients et de leurs adresses")
@ApiResponse(responseCode = "401", description = "Authentification requise")
@ApiResponse(responseCode = "403", description = "Accès refusé")
public interface CustomerControllerSwaggerDoc {

    @Operation(summary = "Recherche les clients, page par page")
    @ApiResponse(responseCode = "200", description = "Page de résultats")
    @ApiResponse(responseCode = "400", description = "Requête invalide")
    PageDTO<CustomerSummaryDTO> search(@ParameterObject CustomerSearchDTO search);

    @Operation(summary = "Retourne un client à partir de son identifiant")
    @ApiResponse(responseCode = "200", description = "Client trouvé")
    @ApiResponse(responseCode = "404", description = "Client introuvable")
    CustomerDTO getById(@Parameter(description = "Identifiant", example = "1") Integer id);

    @Operation(summary = "Crée un client")
    @ApiResponse(responseCode = "201", description = "Client créé")
    @ApiResponse(responseCode = "400", description = "Requête invalide")
    @ApiResponse(responseCode = "422", description = "Commune ou adresse inconnue")
    CustomerDTO create(CustomerInputDTO input);

    @Operation(summary = "Modifie un client")
    @ApiResponse(responseCode = "200", description = "Client modifié")
    @ApiResponse(responseCode = "400", description = "Requête invalide")
    @ApiResponse(responseCode = "404", description = "Client introuvable")
    @ApiResponse(responseCode = "422", description = "Commune ou adresse inconnue")
    CustomerDTO update(@Parameter(description = "Identifiant", example = "1") Integer id, CustomerInputDTO input);

    @Operation(summary = "Supprime un client")
    @ApiResponse(responseCode = "204", description = "Client supprimé", content = @Content)
    @ApiResponse(responseCode = "404", description = "Client introuvable")
    @ApiResponse(responseCode = "409", description = "Client ayant des commandes")
    void delete(@Parameter(description = "Identifiant", example = "1") Integer id);

    @Operation(summary = "Retourne l'historique d'un client, du plus récent au plus ancien")
    @ApiResponse(responseCode = "200", description = "Historique du client")
    @ApiResponse(responseCode = "404", description = "Client introuvable")
    List<HistoryEntryDTO> getHistory(@Parameter(description = "Identifiant", example = "1") Integer id);
}

package com.digicheese.digi_v2.controllers;

import com.digicheese.digi_v2.dtos.HistoryEntryDTO;
import com.digicheese.digi_v2.dtos.PageDTO;
import com.digicheese.digi_v2.dtos.PaginationDTO;
import com.digicheese.digi_v2.dtos.StockCorrectionDTO;
import com.digicheese.digi_v2.dtos.StockDTO;
import com.digicheese.digi_v2.dtos.StockSearchDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;

@Tag(name = "Stocks", description = "Consultation et correction des stocks")
@ApiResponse(responseCode = "401", description = "Authentification requise")
@ApiResponse(responseCode = "403", description = "Accès refusé")
public interface StockControllerSwaggerDoc {

    @Operation(summary = "Recherche les stocks par nom d'article, page par page")
    @ApiResponse(responseCode = "200", description = "Page de stocks")
    @ApiResponse(responseCode = "400", description = "Requête invalide")
    PageDTO<StockDTO> getStocks(@ParameterObject StockSearchDTO search);

    @Operation(summary = "Retourne un stock")
    @ApiResponse(responseCode = "200", description = "Stock")
    @ApiResponse(responseCode = "404", description = "Stock introuvable")
    StockDTO getById(@Parameter(description = "Identifiant du stock", example = "1") Integer id);

    @Operation(summary = "Retourne les mouvements d'un stock, du plus récent au plus ancien")
    @ApiResponse(responseCode = "200", description = "Page de mouvements")
    @ApiResponse(responseCode = "400", description = "Requête invalide")
    @ApiResponse(responseCode = "404", description = "Stock introuvable")
    PageDTO<HistoryEntryDTO> getMovements(
            @Parameter(description = "Identifiant du stock", example = "1") Integer id,
            @ParameterObject PaginationDTO pagination);

    @Operation(summary = "Corrige la quantité d'un stock")
    @ApiResponse(responseCode = "200", description = "Stock corrigé")
    @ApiResponse(responseCode = "400", description = "Requête invalide")
    @ApiResponse(responseCode = "404", description = "Stock introuvable")
    @ApiResponse(responseCode = "409", description = "Quantité modifiée entre-temps")
    @ApiResponse(responseCode = "422", description = "Quantité incohérente avec le motif")
    StockDTO correct(
            @Parameter(description = "Identifiant du stock", example = "1") Integer id, StockCorrectionDTO correction);
}

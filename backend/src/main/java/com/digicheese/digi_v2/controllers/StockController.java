package com.digicheese.digi_v2.controllers;

import com.digicheese.digi_v2.dtos.HistoryEntryDTO;
import com.digicheese.digi_v2.dtos.PageDTO;
import com.digicheese.digi_v2.dtos.PaginationDTO;
import com.digicheese.digi_v2.dtos.StockCorrectionDTO;
import com.digicheese.digi_v2.dtos.StockDTO;
import com.digicheese.digi_v2.dtos.StockSearchDTO;
import com.digicheese.digi_v2.services.IStockService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for stocks, available on /stocks.
 * Every role can read, only administrators and stock operators can change a quantity and read the movements.
 */
@RestController
@RequestMapping("/stocks")
public class StockController implements StockControllerSwaggerDoc {

    private final IStockService stockService;

    public StockController(IStockService stockService) {
        this.stockService = stockService;
    }

    /**
     * Returns the stocks matching a search, page by page.
     *
     * @param search part of the item name, sort and page
     * @return the requested page of stocks
     */
    @Override
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'OP_COLIS', 'OP_STOCK')")
    public PageDTO<StockDTO> getStocks(@Valid @ModelAttribute StockSearchDTO search) {
        return stockService.search(search);
    }

    /**
     * Returns a stock from its identifier.
     *
     * @param id identifier of the stock
     * @return the matching stock
     */
    @Override
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'OP_COLIS', 'OP_STOCK')")
    public StockDTO getById(@PathVariable Integer id) {
        return stockService.getById(id);
    }

    /**
     * Returns the movements of a stock, latest first.
     *
     * @param id identifier of the stock
     * @param pagination requested page
     * @return the requested page of movements
     */
    @Override
    @GetMapping("/{id}/mouvements")
    @PreAuthorize("hasAnyRole('ADMIN', 'OP_STOCK')")
    public PageDTO<HistoryEntryDTO> getMovements(
            @PathVariable Integer id, @Valid @ModelAttribute PaginationDTO pagination) {
        return stockService.getMovements(id, pagination);
    }

    /**
     * Corrects the quantity of a stock, unless it has changed since it was displayed.
     *
     * @param id identifier of the stock
     * @param correction displayed quantity, new quantity, reason and comment
     * @return the corrected stock
     */
    @Override
    @PutMapping("/{id}/quantite")
    @PreAuthorize("hasAnyRole('ADMIN', 'OP_STOCK')")
    public StockDTO correct(@PathVariable Integer id, @Valid @RequestBody StockCorrectionDTO correction) {
        return stockService.correct(id, correction);
    }
}

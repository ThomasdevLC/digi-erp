package com.digicheese.digi_v2.controllers;

import com.digicheese.digi_v2.dtos.PageDTO;
import com.digicheese.digi_v2.dtos.StockDTO;
import com.digicheese.digi_v2.dtos.StockSearchDTO;
import com.digicheese.digi_v2.services.IStockService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for stocks, available on /stocks.
 * Every role can read.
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
}

package com.digicheese.digi_v2.controllers;

import com.digicheese.digi_v2.dtos.InventoryDTO;
import com.digicheese.digi_v2.dtos.InventoryInputDTO;
import com.digicheese.digi_v2.dtos.InventorySummaryDTO;
import com.digicheese.digi_v2.dtos.PageDTO;
import com.digicheese.digi_v2.dtos.PaginationDTO;
import com.digicheese.digi_v2.services.IInventoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for inventories, available on /inventaires.
 * Restricted to administrators and stock operators. An inventory cannot be changed once saved.
 */
@RestController
@RequestMapping("/inventaires")
@PreAuthorize("hasAnyRole('ADMIN', 'OP_STOCK')")
public class InventoryController implements InventoryControllerSwaggerDoc {

    private final IInventoryService inventoryService;

    public InventoryController(IInventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    /**
     * Returns the inventories, latest first.
     *
     * @param pagination requested page
     * @return the requested page of inventories
     */
    @Override
    @GetMapping
    public PageDTO<InventorySummaryDTO> getAll(@Valid @ModelAttribute PaginationDTO pagination) {
        return inventoryService.getAll(pagination);
    }

    /**
     * Returns an inventory with its counted items.
     *
     * @param id number of the inventory
     * @return the matching inventory
     */
    @Override
    @GetMapping("/{id}")
    public InventoryDTO getById(@PathVariable Integer id) {
        return inventoryService.getById(id);
    }

    /**
     * Saves an inventory and updates the stock of the counted items only.
     *
     * @param input comment and counted items
     * @return the saved inventory
     */
    @Override
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public InventoryDTO create(@Valid @RequestBody InventoryInputDTO input) {
        return inventoryService.create(input);
    }
}

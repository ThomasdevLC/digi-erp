package com.digicheese.digi_v2.controllers;

import com.digicheese.digi_v2.dtos.PageDTO;
import com.digicheese.digi_v2.dtos.PageSearchDTO;
import com.digicheese.digi_v2.dtos.TownDTO;
import com.digicheese.digi_v2.dtos.TownInputDTO;
import com.digicheese.digi_v2.services.ITownService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for towns, available on /communes.
 * Restricted to administrators and parcel operators, only administrators can write.
 */
@RestController
@RequestMapping("/communes")
public class TownController implements TownControllerSwaggerDoc {

    private static final String CAN_READ = "hasAnyRole('ADMIN', 'OP_COLIS')";
    private static final String CAN_WRITE = "hasRole('ADMIN')";

    private final ITownService townService;

    public TownController(ITownService townService) {
        this.townService = townService;
    }

    /**
     * Returns the towns matching a search, page by page.
     *
     * @param search searched text and page
     * @return the requested page
     */
    @Override
    @GetMapping
    @PreAuthorize(CAN_READ)
    public PageDTO<TownDTO> search(@Valid @ModelAttribute PageSearchDTO search) {
        return townService.search(search);
    }

    /**
     * Returns a town from its identifier.
     *
     * @param id identifier
     * @return the matching data
     */
    @Override
    @GetMapping("/{id}")
    @PreAuthorize(CAN_READ)
    public TownDTO getById(@PathVariable Integer id) {
        return townService.getById(id);
    }

    /**
     * Creates a town.
     *
     * @param input data to save
     * @return the created data
     */
    @Override
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(CAN_WRITE)
    public TownDTO create(@Valid @RequestBody TownInputDTO input) {
        return townService.create(input);
    }

    /**
     * Replaces the data of a town.
     *
     * @param id identifier
     * @param input data to save
     * @return the updated data
     */
    @Override
    @PutMapping("/{id}")
    @PreAuthorize(CAN_WRITE)
    public TownDTO update(@PathVariable Integer id, @Valid @RequestBody TownInputDTO input) {
        return townService.update(id, input);
    }

    /**
     * Deletes a town.
     *
     * @param id identifier
     */
    @Override
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(CAN_WRITE)
    public void delete(@PathVariable Integer id) {
        townService.delete(id);
    }
}

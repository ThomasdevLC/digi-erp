package com.digicheese.digi_v2.controllers;

import com.digicheese.digi_v2.dtos.PackagingDTO;
import com.digicheese.digi_v2.dtos.PackagingInputDTO;
import com.digicheese.digi_v2.dtos.PageDTO;
import com.digicheese.digi_v2.dtos.PageSearchDTO;
import com.digicheese.digi_v2.services.IPackagingService;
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
 * REST controller for packagings, available on /emballages.
 * Restricted to administrators and parcel operators, only administrators can write.
 */
@RestController
@RequestMapping("/emballages")
public class PackagingController implements PackagingControllerSwaggerDoc {

    private static final String CAN_READ = "hasAnyRole('ADMIN', 'OP_COLIS')";
    private static final String CAN_WRITE = "hasRole('ADMIN')";

    private final IPackagingService packagingService;

    public PackagingController(IPackagingService packagingService) {
        this.packagingService = packagingService;
    }

    /**
     * Returns the packagings matching a search, page by page.
     *
     * @param search searched text and page
     * @return the requested page
     */
    @Override
    @GetMapping
    @PreAuthorize(CAN_READ)
    public PageDTO<PackagingDTO> search(@Valid @ModelAttribute PageSearchDTO search) {
        return packagingService.search(search);
    }

    /**
     * Returns a packaging from its identifier.
     *
     * @param id identifier
     * @return the matching data
     */
    @Override
    @GetMapping("/{id}")
    @PreAuthorize(CAN_READ)
    public PackagingDTO getById(@PathVariable Integer id) {
        return packagingService.getById(id);
    }

    /**
     * Creates a packaging.
     *
     * @param input data to save
     * @return the created data
     */
    @Override
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(CAN_WRITE)
    public PackagingDTO create(@Valid @RequestBody PackagingInputDTO input) {
        return packagingService.create(input);
    }

    /**
     * Replaces the data of a packaging.
     *
     * @param id identifier
     * @param input data to save
     * @return the updated data
     */
    @Override
    @PutMapping("/{id}")
    @PreAuthorize(CAN_WRITE)
    public PackagingDTO update(@PathVariable Integer id, @Valid @RequestBody PackagingInputDTO input) {
        return packagingService.update(id, input);
    }

    /**
     * Deletes a packaging.
     *
     * @param id identifier
     */
    @Override
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(CAN_WRITE)
    public void delete(@PathVariable Integer id) {
        packagingService.delete(id);
    }
}

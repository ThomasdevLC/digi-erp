package com.digicheese.digi_v2.controllers;

import com.digicheese.digi_v2.dtos.PageDTO;
import com.digicheese.digi_v2.dtos.PageSearchDTO;
import com.digicheese.digi_v2.dtos.ShippingFeeDTO;
import com.digicheese.digi_v2.dtos.ShippingFeeInputDTO;
import com.digicheese.digi_v2.services.IShippingFeeService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for shipping fees, available on /frais-envoi.
 * Restricted to administrators and parcel operators, only administrators can write.
 */
@RestController
@RequestMapping("/frais-envoi")
public class ShippingFeeController implements ShippingFeeControllerSwaggerDoc {

    private static final String CAN_READ = "hasAnyRole('ADMIN', 'OP_COLIS')";
    private static final String CAN_WRITE = "hasRole('ADMIN')";

    private final IShippingFeeService shippingFeeService;

    public ShippingFeeController(IShippingFeeService shippingFeeService) {
        this.shippingFeeService = shippingFeeService;
    }

    /**
     * Returns the shipping fees matching a search, page by page.
     *
     * @param search searched text and page
     * @return the requested page
     */
    @Override
    @GetMapping
    @PreAuthorize(CAN_READ)
    public PageDTO<ShippingFeeDTO> search(@Valid @ModelAttribute PageSearchDTO search) {
        return shippingFeeService.search(search);
    }

    /**
     * Returns a shipping fee from its identifier.
     *
     * @param id identifier
     * @return the matching data
     */
    @Override
    @GetMapping("/{id}")
    @PreAuthorize(CAN_READ)
    public ShippingFeeDTO getById(@PathVariable Integer id) {
        return shippingFeeService.getById(id);
    }

    /**
     * Returns the fee applying to a weight: the first one whose maximum covers it.
     *
     * @param weightGrams total weight in grams
     * @return the applicable fee
     */
    @Override
    @GetMapping("/applicable")
    @PreAuthorize(CAN_READ)
    public ShippingFeeDTO getApplicable(@RequestParam int weightGrams) {
        return shippingFeeService.getApplicable(weightGrams);
    }

    /**
     * Creates a shipping fee.
     *
     * @param input data to save
     * @return the created data
     */
    @Override
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(CAN_WRITE)
    public ShippingFeeDTO create(@Valid @RequestBody ShippingFeeInputDTO input) {
        return shippingFeeService.create(input);
    }

    /**
     * Replaces the data of a shipping fee.
     *
     * @param id identifier
     * @param input data to save
     * @return the updated data
     */
    @Override
    @PutMapping("/{id}")
    @PreAuthorize(CAN_WRITE)
    public ShippingFeeDTO update(@PathVariable Integer id, @Valid @RequestBody ShippingFeeInputDTO input) {
        return shippingFeeService.update(id, input);
    }

    /**
     * Deletes a shipping fee.
     *
     * @param id identifier
     */
    @Override
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(CAN_WRITE)
    public void delete(@PathVariable Integer id) {
        shippingFeeService.delete(id);
    }
}

package com.digicheese.digi_v2.controllers;

import com.digicheese.digi_v2.dtos.OrderDTO;
import com.digicheese.digi_v2.dtos.PackagingChoiceDTO;
import com.digicheese.digi_v2.dtos.PackagingProposalDTO;
import com.digicheese.digi_v2.services.IOrderPackagingService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for the packaging of an order, available on /commandes/{id}/conditionnement.
 * Restricted to administrators and parcel operators.
 */
@RestController
@RequestMapping("/commandes/{id}/conditionnement")
@PreAuthorize("hasAnyRole('ADMIN', 'OP_COLIS')")
public class OrderPackagingController implements OrderPackagingControllerSwaggerDoc {

    private final IOrderPackagingService orderPackagingService;

    public OrderPackagingController(IOrderPackagingService orderPackagingService) {
        this.orderPackagingService = orderPackagingService;
    }

    /**
     * Calculates the packagings suiting a pending order, without saving anything.
     *
     * @param id number of the order
     * @return valid and rejected packagings, with the recommended one
     */
    @Override
    @GetMapping
    public PackagingProposalDTO calculate(@PathVariable Integer id) {
        return orderPackagingService.calculate(id);
    }

    /**
     * Validates a packaging: takes the items out of the stock and starts the preparation.
     *
     * @param id number of the order
     * @param choice chosen packaging
     * @return the updated order
     */
    @Override
    @PostMapping
    public OrderDTO validate(@PathVariable Integer id, @Valid @RequestBody PackagingChoiceDTO choice) {
        return orderPackagingService.validate(id, choice);
    }
}

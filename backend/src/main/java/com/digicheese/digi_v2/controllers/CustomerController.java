package com.digicheese.digi_v2.controllers;

import com.digicheese.digi_v2.dtos.CustomerDTO;
import com.digicheese.digi_v2.dtos.CustomerInputDTO;
import com.digicheese.digi_v2.dtos.CustomerSearchDTO;
import com.digicheese.digi_v2.dtos.CustomerSummaryDTO;
import com.digicheese.digi_v2.dtos.HistoryEntryDTO;
import com.digicheese.digi_v2.dtos.PageDTO;
import com.digicheese.digi_v2.services.ICustomerService;
import jakarta.validation.Valid;
import java.util.List;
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
 * REST controller for customers, available on /clients.
 * Restricted to administrators and parcel operators: these are personal data.
 */
@RestController
@RequestMapping("/clients")
public class CustomerController implements CustomerControllerSwaggerDoc {

    private static final String CAN_READ = "hasAnyRole('ADMIN', 'OP_COLIS')";
    private static final String CAN_WRITE = "hasAnyRole('ADMIN', 'OP_COLIS')";

    private final ICustomerService customerService;

    public CustomerController(ICustomerService customerService) {
        this.customerService = customerService;
    }

    /**
     * Returns the customers matching a search, page by page.
     *
     * @param search searched text and page
     * @return the requested page
     */
    @Override
    @GetMapping
    @PreAuthorize(CAN_READ)
    public PageDTO<CustomerSummaryDTO> search(@Valid @ModelAttribute CustomerSearchDTO search) {
        return customerService.search(search);
    }

    /**
     * Returns a customer from its identifier.
     *
     * @param id identifier
     * @return the matching data
     */
    @Override
    @GetMapping("/{id}")
    @PreAuthorize(CAN_READ)
    public CustomerDTO getById(@PathVariable Integer id) {
        return customerService.getById(id);
    }

    /**
     * Returns the history of a customer, latest first.
     *
     * @param id identifier
     * @return the recorded actions
     */
    @Override
    @GetMapping("/{id}/historique")
    @PreAuthorize(CAN_READ)
    public List<HistoryEntryDTO> getHistory(@PathVariable Integer id) {
        return customerService.getHistory(id);
    }

    /**
     * Creates a customer.
     *
     * @param input data to save
     * @return the created data
     */
    @Override
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(CAN_WRITE)
    public CustomerDTO create(@Valid @RequestBody CustomerInputDTO input) {
        return customerService.create(input);
    }

    /**
     * Replaces the data of a customer.
     *
     * @param id identifier
     * @param input data to save
     * @return the updated data
     */
    @Override
    @PutMapping("/{id}")
    @PreAuthorize(CAN_WRITE)
    public CustomerDTO update(@PathVariable Integer id, @Valid @RequestBody CustomerInputDTO input) {
        return customerService.update(id, input);
    }

    /**
     * Deletes a customer.
     *
     * @param id identifier
     */
    @Override
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(CAN_WRITE)
    public void delete(@PathVariable Integer id) {
        customerService.delete(id);
    }
}

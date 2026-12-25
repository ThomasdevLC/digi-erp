package com.digicheese.digi_v2.controllers;

import com.digicheese.digi_v2.dtos.HistoryEntryDTO;
import com.digicheese.digi_v2.dtos.OrderCreateDTO;
import com.digicheese.digi_v2.dtos.OrderDTO;
import com.digicheese.digi_v2.dtos.OrderSearchDTO;
import com.digicheese.digi_v2.dtos.OrderSummaryDTO;
import com.digicheese.digi_v2.dtos.OrderUpdateDTO;
import com.digicheese.digi_v2.dtos.PageDTO;
import com.digicheese.digi_v2.dtos.ShipmentDTO;
import com.digicheese.digi_v2.dtos.TrackingNumberDTO;
import com.digicheese.digi_v2.services.IOrderService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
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
 * REST controller for orders, available on /commandes.
 * Restricted to administrators and parcel operators: orders contain personal data.
 */
@RestController
@RequestMapping("/commandes")
@PreAuthorize("hasAnyRole('ADMIN', 'OP_COLIS')")
public class OrderController implements OrderControllerSwaggerDoc {

    private final IOrderService orderService;

    public OrderController(IOrderService orderService) {
        this.orderService = orderService;
    }

    /**
     * Returns the orders matching a search, page by page.
     *
     * @param search status, customer, searched text, sort and page
     * @return the requested page
     */
    @Override
    @GetMapping
    public PageDTO<OrderSummaryDTO> search(@Valid @ModelAttribute OrderSearchDTO search) {
        return orderService.search(search);
    }

    /**
     * Returns an order from its number.
     *
     * @param id number of the order
     * @return the matching order
     */
    @Override
    @GetMapping("/{id}")
    public OrderDTO getById(@PathVariable Integer id) {
        return orderService.getById(id);
    }

    /**
     * Returns the history of an order, latest first.
     *
     * @param id number of the order
     * @return the recorded actions
     */
    @Override
    @GetMapping("/{id}/historique")
    public List<HistoryEntryDTO> getHistory(@PathVariable Integer id) {
        return orderService.getHistory(id);
    }

    /**
     * Creates a pending order when the stock is sufficient.
     *
     * @param input customer, address, comment and items
     * @return the created order
     */
    @Override
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderDTO create(@Valid @RequestBody OrderCreateDTO input) {
        return orderService.create(input);
    }

    /**
     * Updates an order which is still pending.
     *
     * @param id number of the order
     * @param input address, comment and items
     * @return the updated order
     */
    @Override
    @PutMapping("/{id}")
    public OrderDTO update(@PathVariable Integer id, @Valid @RequestBody OrderUpdateDTO input) {
        return orderService.update(id, input);
    }

    /**
     * Ships an order whose packaging has been validated.
     *
     * @param id number of the order
     * @param shipment optional tracking number
     * @return the shipped order
     */
    @Override
    @PostMapping("/{id}/expedition")
    public OrderDTO ship(@PathVariable Integer id, @Valid @RequestBody ShipmentDTO shipment) {
        return orderService.ship(id, shipment);
    }

    /**
     * Saves the tracking number of an order being prepared or already shipped.
     *
     * @param id number of the order
     * @param input tracking number
     * @return the updated order
     */
    @Override
    @PutMapping("/{id}/suivi")
    public OrderDTO setTrackingNumber(@PathVariable Integer id, @Valid @RequestBody TrackingNumberDTO input) {
        return orderService.setTrackingNumber(id, input);
    }
}

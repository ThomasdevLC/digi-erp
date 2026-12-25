package com.digicheese.digi_v2.controllers;

import com.digicheese.digi_v2.dtos.MessageDTO;
import com.digicheese.digi_v2.models.CommunicationType;
import com.digicheese.digi_v2.services.IOrderCommunicationService;
import com.digicheese.digi_v2.services.IOrderDocumentService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for the messages and documents of an order.
 * Restricted to administrators and parcel operators. Nothing is ever sent automatically.
 */
@RestController
@RequestMapping("/commandes/{id}")
@PreAuthorize("hasAnyRole('ADMIN', 'OP_COLIS')")
public class OrderCommunicationController implements OrderCommunicationControllerSwaggerDoc {

    private final IOrderCommunicationService orderCommunicationService;
    private final IOrderDocumentService orderDocumentService;

    public OrderCommunicationController(
            IOrderCommunicationService orderCommunicationService, IOrderDocumentService orderDocumentService) {
        this.orderCommunicationService = orderCommunicationService;
        this.orderDocumentService = orderDocumentService;
    }

    /**
     * Returns the message for the customer, without sending it.
     *
     * @param id number of the order
     * @param type confirmation or avis-expedition
     * @return the message
     */
    @Override
    @GetMapping("/communications/{type}")
    public MessageDTO preview(@PathVariable Integer id, @PathVariable CommunicationType type) {
        return orderCommunicationService.preview(id, type);
    }

    /**
     * Sends the message to the email address of the customer.
     *
     * @param id number of the order
     * @param type confirmation or avis-expedition
     * @return the sent message
     */
    @Override
    @PostMapping("/communications/{type}/envoi")
    public MessageDTO send(@PathVariable Integer id, @PathVariable CommunicationType type) {
        return orderCommunicationService.send(id, type);
    }

    /**
     * Creates the PDF letter equivalent to the message.
     *
     * @param id number of the order
     * @param type confirmation or avis-expedition
     * @return the file to download
     */
    @Override
    @GetMapping("/communications/{type}/courrier.pdf")
    public ResponseEntity<byte[]> createLetter(@PathVariable Integer id, @PathVariable CommunicationType type) {
        return FileResponse.of(orderCommunicationService.createLetter(id, type));
    }

    /**
     * Creates the PDF slip used to prepare the parcel of an order.
     *
     * @param id number of the order
     * @return the file to download
     */
    @Override
    @GetMapping("/bon-de-preparation.pdf")
    public ResponseEntity<byte[]> createPreparationSlip(@PathVariable Integer id) {
        return FileResponse.of(orderDocumentService.createPreparationSlip(id));
    }
}

package com.digicheese.digi_v2.controllers;

import com.digicheese.digi_v2.dtos.MessageDTO;
import com.digicheese.digi_v2.dtos.RecipientDTO;
import com.digicheese.digi_v2.services.IReplenishmentService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for the replenishment message, available on /reapprovisionnement.
 * Restricted to administrators and stock operators.
 */
@RestController
@RequestMapping("/reapprovisionnement")
@PreAuthorize("hasAnyRole('ADMIN', 'OP_STOCK')")
public class ReplenishmentController implements ReplenishmentControllerSwaggerDoc {

    private final IReplenishmentService replenishmentService;

    public ReplenishmentController(IReplenishmentService replenishmentService) {
        this.replenishmentService = replenishmentService;
    }

    /**
     * Returns the message listing the items to replenish, without sending it.
     *
     * @return the message
     */
    @Override
    @GetMapping
    public MessageDTO preview() {
        return replenishmentService.preview();
    }

    /**
     * Creates the text file holding the same message.
     *
     * @return the file to download
     */
    @Override
    @GetMapping("/message.txt")
    public ResponseEntity<byte[]> createFile() {
        return FileResponse.of(replenishmentService.createFile());
    }

    /**
     * Sends the message to an address.
     *
     * @param recipient email address of the recipient
     * @return the sent message
     */
    @Override
    @PostMapping("/envoi")
    public MessageDTO send(@Valid @RequestBody RecipientDTO recipient) {
        return replenishmentService.send(recipient);
    }
}

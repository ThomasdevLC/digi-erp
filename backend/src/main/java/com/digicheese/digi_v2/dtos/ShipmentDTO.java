package com.digicheese.digi_v2.dtos;

import jakarta.validation.constraints.Size;

public record ShipmentDTO(
        @Size(max = 50, message = "Le numéro de suivi ne peut pas dépasser 50 caractères")
        String trackingNumber) {

    public ShipmentDTO {
        trackingNumber = CustomerInputDTO.emptyToNull(trackingNumber);
    }
}

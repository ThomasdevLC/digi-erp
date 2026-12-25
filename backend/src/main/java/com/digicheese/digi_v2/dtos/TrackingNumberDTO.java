package com.digicheese.digi_v2.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TrackingNumberDTO(
        @NotBlank(message = "Le numéro de suivi est obligatoire")
        @Size(max = 50, message = "Le numéro de suivi ne peut pas dépasser 50 caractères")
        String trackingNumber) {

    public TrackingNumberDTO {
        trackingNumber = CustomerInputDTO.emptyToNull(trackingNumber);
    }
}

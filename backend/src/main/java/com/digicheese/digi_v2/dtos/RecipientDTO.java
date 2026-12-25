package com.digicheese.digi_v2.dtos;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RecipientDTO(
        @NotBlank(message = "L'adresse du destinataire est obligatoire")
        @Email(message = "L'email est mal formé")
        @Size(max = 255, message = "L'email ne peut pas dépasser 255 caractères")
        String recipient) {

    public RecipientDTO {
        recipient = CustomerInputDTO.emptyToNull(recipient);
    }
}

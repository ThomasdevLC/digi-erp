package com.digicheese.digi_v2.dtos;

import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AddressInputDTO(
        @Parameter(description = "Identifiant de l'adresse à modifier, absent pour une nouvelle adresse")
        Integer id,

        @NotBlank(message = "Le numéro est obligatoire")
        @Size(max = 10, message = "Le numéro ne peut pas dépasser 10 caractères")
        String streetNumber,

        @NotBlank(message = "La voie est obligatoire")
        @Size(max = 150, message = "La voie ne peut pas dépasser 150 caractères")
        String streetName,

        @Size(max = 100, message = "Le complément 1 ne peut pas dépasser 100 caractères")
        String addition1,

        @Size(max = 100, message = "Le complément 2 ne peut pas dépasser 100 caractères")
        String addition2,

        @Size(max = 100, message = "Le complément 3 ne peut pas dépasser 100 caractères")
        String addition3,

        @NotNull(message = "La commune est obligatoire") Integer townId) {

    public AddressInputDTO {
        streetNumber = streetNumber == null ? null : streetNumber.trim();
        streetName = streetName == null ? null : streetName.trim();
        addition1 = CustomerInputDTO.emptyToNull(addition1);
        addition2 = CustomerInputDTO.emptyToNull(addition2);
        addition3 = CustomerInputDTO.emptyToNull(addition3);
    }
}

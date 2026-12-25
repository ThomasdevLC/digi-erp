package com.digicheese.digi_v2.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record TownInputDTO(
        @NotBlank(message = "Le nom est obligatoire")
        @Size(max = 100, message = "Le nom ne peut pas dépasser 100 caractères")
        String name,

        @NotNull(message = "Le code postal est obligatoire")
        @Pattern(regexp = "[0-9]{5}", message = "Le code postal doit contenir 5 chiffres")
        String postalCode) {

    public TownInputDTO {
        name = name == null ? null : name.trim();
        postalCode = postalCode == null ? null : postalCode.trim();
    }
}

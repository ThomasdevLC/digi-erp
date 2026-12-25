package com.digicheese.digi_v2.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record ShippingFeeInputDTO(
        @NotBlank(message = "Le libellé est obligatoire")
        @Size(max = 100, message = "Le libellé ne peut pas dépasser 100 caractères")
        String label,

        @NotNull(message = "Le poids maximum est obligatoire")
        @Positive(message = "Le poids maximum doit être supérieur à zéro")
        Integer maxWeightGrams,

        @NotNull(message = "Le prix est obligatoire") @PositiveOrZero(message = "Le prix ne peut pas être négatif")
        Integer priceCents) {

    public ShippingFeeInputDTO {
        label = label == null ? null : label.trim();
    }
}

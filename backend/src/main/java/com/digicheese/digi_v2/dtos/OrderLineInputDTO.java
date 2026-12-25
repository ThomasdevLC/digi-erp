package com.digicheese.digi_v2.dtos;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record OrderLineInputDTO(
        @NotNull(message = "L'article est obligatoire") Integer itemId,

        @NotNull(message = "La quantité est obligatoire")
        @Positive(message = "La quantité doit être supérieure à zéro")
        @Max(value = 100_000, message = "La quantité ne peut pas dépasser 100 000")
        Integer quantity) {}

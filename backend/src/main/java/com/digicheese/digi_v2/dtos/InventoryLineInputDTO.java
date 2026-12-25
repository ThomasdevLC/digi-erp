package com.digicheese.digi_v2.dtos;

import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record InventoryLineInputDTO(
        @NotNull(message = "L'article est obligatoire") Integer itemId,

        @Parameter(description = "Quantité affichée au moment de la saisie")
        @NotNull(message = "La quantité affichée est obligatoire")
        Integer expectedQuantity,

        @NotNull(message = "La quantité comptée est obligatoire")
        @PositiveOrZero(message = "La quantité ne peut pas être négative")
        @Max(value = 1_000_000, message = "La quantité ne peut pas dépasser 1 000 000")
        Integer countedQuantity) {}

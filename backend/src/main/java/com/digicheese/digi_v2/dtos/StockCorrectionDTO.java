package com.digicheese.digi_v2.dtos;

import com.digicheese.digi_v2.models.StockCorrectionReason;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record StockCorrectionDTO(
        @Parameter(description = "Quantité affichée au moment de la saisie")
        @NotNull(message = "La quantité affichée est obligatoire")
        Integer expectedQuantity,

        @NotNull(message = "La quantité est obligatoire")
        @PositiveOrZero(message = "La quantité ne peut pas être négative")
        @Max(value = 1_000_000, message = "La quantité ne peut pas dépasser 1 000 000")
        Integer quantity,

        @NotNull(message = "Le motif est obligatoire") StockCorrectionReason reason,

        @Size(max = 500, message = "Le commentaire ne peut pas dépasser 500 caractères")
        String comment) {

    public StockCorrectionDTO {
        comment = CustomerInputDTO.emptyToNull(comment);
    }
}

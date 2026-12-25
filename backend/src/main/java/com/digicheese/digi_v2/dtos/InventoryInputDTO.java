package com.digicheese.digi_v2.dtos;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record InventoryInputDTO(
        @Size(max = 500, message = "Le commentaire ne peut pas dépasser 500 caractères")
        String comment,

        @NotEmpty(message = "Au moins un article compté est obligatoire")
        @Size(max = 5000, message = "Un inventaire ne peut pas dépasser 5 000 articles")
        List<@NotNull(message = "L'article est obligatoire") @Valid InventoryLineInputDTO> lines) {

    public InventoryInputDTO {
        comment = CustomerInputDTO.emptyToNull(comment);
    }
}

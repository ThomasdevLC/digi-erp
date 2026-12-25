package com.digicheese.digi_v2.dtos;

import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record OrderUpdateDTO(
        @Parameter(description = "Nouvelle adresse du client à copier, absente pour garder celle de la commande")
        Integer addressId,

        @Size(max = 500, message = "Le commentaire ne peut pas dépasser 500 caractères")
        String comment,

        @NotEmpty(message = "Au moins un article est obligatoire")
        @Size(max = 100, message = "Une commande ne peut pas dépasser 100 articles différents")
        List<@NotNull(message = "L'article est obligatoire") @Valid OrderLineInputDTO> lines) {

    public OrderUpdateDTO {
        comment = CustomerInputDTO.emptyToNull(comment);
    }
}

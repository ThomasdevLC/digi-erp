package com.digicheese.digi_v2.dtos;

import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Sort;

public record CustomerSearchDTO(
        @Parameter(description = "Partie du nom, du prénom ou de l'email")
        String search,

        @Parameter(description = "Critère de tri, LASTNAME par défaut")
        CustomerSortField sort,

        @Parameter(description = "Sens du tri, ASC par défaut")
        Sort.Direction direction,

        @Parameter(description = "Numéro de la page, commence à 0", example = "0")
        @Min(value = 0, message = "Le numéro de page ne peut pas être négatif")
        @Max(value = 1_000_000, message = "Le numéro de page ne peut pas dépasser 1 000 000")
        Integer page,

        @Parameter(description = "Nombre de lignes par page, 20 par défaut", example = "20")
        @Min(value = 1, message = "La taille de page doit être comprise entre 1 et 100")
        @Max(value = 100, message = "La taille de page doit être comprise entre 1 et 100")
        Integer size) {

    private static final int DEFAULT_SIZE = 20;

    public CustomerSearchDTO {
        search = search == null ? "" : search.trim();
        sort = sort == null ? CustomerSortField.LASTNAME : sort;
        direction = direction == null ? Sort.Direction.ASC : direction;
        page = page == null ? 0 : page;
        size = size == null ? DEFAULT_SIZE : size;
    }
}

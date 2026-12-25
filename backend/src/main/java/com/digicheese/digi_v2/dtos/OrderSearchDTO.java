package com.digicheese.digi_v2.dtos;

import com.digicheese.digi_v2.models.OrderStatus;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Sort;

public record OrderSearchDTO(
        @Parameter(description = "Numéro de commande ou partie du nom du client")
        String search,

        @Parameter(description = "Statut des commandes, tous par défaut")
        OrderStatus status,

        @Parameter(description = "Identifiant du client, tous par défaut")
        Integer customerId,

        @Parameter(description = "Critère de tri, NUMBER par défaut")
        OrderSortField sort,

        @Parameter(description = "Sens du tri, DESC par défaut")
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

    public OrderSearchDTO {
        search = search == null ? "" : search.trim();
        sort = sort == null ? OrderSortField.NUMBER : sort;
        direction = direction == null ? Sort.Direction.DESC : direction;
        page = page == null ? 0 : page;
        size = size == null ? DEFAULT_SIZE : size;
    }
}

package com.digicheese.digi_v2.dtos;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record ItemInputDTO(
        @NotBlank(message = "Le nom est obligatoire")
        @Size(max = 150, message = "Le nom ne peut pas dépasser 150 caractères")
        String name,

        @NotNull(message = "Le poids est obligatoire") @Positive(message = "Le poids doit être supérieur à zéro")
        Integer weightGrams,

        @NotNull(message = "La longueur est obligatoire")
        @Positive(message = "La longueur doit être supérieure à zéro")
        @Max(value = 100_000, message = "La longueur ne peut pas dépasser 100 000 mm")
        Integer lengthMm,

        @NotNull(message = "La largeur est obligatoire")
        @Positive(message = "La largeur doit être supérieure à zéro")
        @Max(value = 100_000, message = "La largeur ne peut pas dépasser 100 000 mm")
        Integer widthMm,

        @NotNull(message = "La hauteur est obligatoire")
        @Positive(message = "La hauteur doit être supérieure à zéro")
        @Max(value = 100_000, message = "La hauteur ne peut pas dépasser 100 000 mm")
        Integer heightMm,

        @NotNull(message = "Les points sont obligatoires")
        @PositiveOrZero(message = "Les points ne peuvent pas être négatifs")
        Integer points,

        @NotNull(message = "La valeur est obligatoire") @PositiveOrZero(message = "La valeur ne peut pas être négative")
        Integer valueCents) {

    public ItemInputDTO {
        name = name == null ? null : name.trim();
    }
}

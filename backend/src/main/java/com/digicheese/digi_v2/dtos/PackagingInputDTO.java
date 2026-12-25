package com.digicheese.digi_v2.dtos;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record PackagingInputDTO(
        @NotBlank(message = "Le nom est obligatoire")
        @Size(max = 150, message = "Le nom ne peut pas dépasser 150 caractères")
        String name,

        @NotNull(message = "La longueur intérieure est obligatoire")
        @Positive(message = "La longueur intérieure doit être supérieure à zéro")
        @Max(value = 100_000, message = "La longueur intérieure ne peut pas dépasser 100 000 mm")
        Integer lengthMm,

        @NotNull(message = "La largeur intérieure est obligatoire")
        @Positive(message = "La largeur intérieure doit être supérieure à zéro")
        @Max(value = 100_000, message = "La largeur intérieure ne peut pas dépasser 100 000 mm")
        Integer widthMm,

        @NotNull(message = "La hauteur intérieure est obligatoire")
        @Positive(message = "La hauteur intérieure doit être supérieure à zéro")
        @Max(value = 100_000, message = "La hauteur intérieure ne peut pas dépasser 100 000 mm")
        Integer heightMm,

        @NotNull(message = "Le poids à vide est obligatoire")
        @Positive(message = "Le poids à vide doit être supérieur à zéro")
        Integer weightGrams) {

    public PackagingInputDTO {
        name = name == null ? null : name.trim();
    }
}

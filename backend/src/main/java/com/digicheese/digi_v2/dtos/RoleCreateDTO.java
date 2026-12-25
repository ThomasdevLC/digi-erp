package com.digicheese.digi_v2.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RoleCreateDTO(
        @NotBlank(message = "Le libellé du rôle est obligatoire")
        @Size(max = 100, message = "Le libellé du rôle ne peut pas dépasser 100 caractères")
        String roleLabel) {}

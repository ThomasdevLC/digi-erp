package com.digicheese.digi_v2.dtos;

import jakarta.validation.constraints.NotNull;

public record PackagingChoiceDTO(
        @NotNull(message = "L'emballage est obligatoire") Integer packagingId) {}

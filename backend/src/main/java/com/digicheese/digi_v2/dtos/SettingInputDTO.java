package com.digicheese.digi_v2.dtos;

import jakarta.validation.constraints.NotNull;

public record SettingInputDTO(
        @NotNull(message = "La valeur est obligatoire") Integer value) {}

package com.digicheese.digi_v2.dtos;

import io.swagger.v3.oas.annotations.media.Schema;

public record PackagingUsageDTO(
        @Schema(description = "Emballage, absent pour les colis expédiés sans conditionnement enregistré")
        String packagingName,

        long parcels) {}

package com.digicheese.digi_v2.dtos;

import io.swagger.v3.oas.annotations.media.Schema;

public record MonthlyActivityDTO(
        @Schema(description = "Mois", example = "2026-01") String month, long createdOrders, long shippedOrders) {}

package com.digicheese.digi_v2.dtos;

import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.format.annotation.DateTimeFormat;

@ValidPeriod
public record PeriodDTO(
        @Parameter(description = "Premier jour, inclus", example = "2026-01-01")
        @NotNull(message = "La date de début est obligatoire")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate start,

        @Parameter(description = "Dernier jour, inclus", example = "2026-01-31")
        @NotNull(message = "La date de fin est obligatoire")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate end) {

    private static final ZoneId ZONE = ZoneId.of("Europe/Paris");

    public Instant startsAt() {
        return start.atStartOfDay(ZONE).toInstant();
    }

    // Excluded: first instant of the following day
    public Instant endsBefore() {
        return end.plusDays(1).atStartOfDay(ZONE).toInstant();
    }
}

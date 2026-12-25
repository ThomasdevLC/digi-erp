package com.digicheese.digi_v2.dtos;

import io.swagger.v3.oas.annotations.media.Schema;

public record MessageDTO(
        String subject,
        String body,

        @Schema(description = "Adresse du destinataire, absente si elle est inconnue ou à saisir")
        String recipient,

        @Schema(description = "Raison pour laquelle l'email ne peut pas partir, absente s'il le peut")
        String unavailableReason) {}

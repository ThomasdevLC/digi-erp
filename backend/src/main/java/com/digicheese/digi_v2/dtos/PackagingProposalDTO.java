package com.digicheese.digi_v2.dtos;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

public record PackagingProposalDTO(
        long itemsVolumeMm3,
        long itemsWeightGrams,
        int fillRatePercent,

        @Schema(description = "Absent si aucune tranche de frais ne couvre le poids")
        Integer recommendedPackagingId,

        List<PackagingOptionDTO> packagings,
        List<RejectedPackagingDTO> rejectedPackagings) {}

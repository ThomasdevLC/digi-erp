package com.digicheese.digi_v2.mappers;

import com.digicheese.digi_v2.dtos.PackagingDTO;
import com.digicheese.digi_v2.models.Packaging;

public class PackagingMapper {

    public static PackagingDTO toDTO(Packaging packaging) {
        return new PackagingDTO(
                packaging.getId(),
                packaging.getName(),
                packaging.getLengthMm(),
                packaging.getWidthMm(),
                packaging.getHeightMm(),
                packaging.getVolumeMm3(),
                packaging.getWeightGrams(),
                packaging.getUpdatedBy(),
                packaging.getUpdatedAt());
    }
}

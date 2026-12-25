package com.digicheese.digi_v2.mappers;

import com.digicheese.digi_v2.dtos.TownDTO;
import com.digicheese.digi_v2.models.Town;

public class TownMapper {

    public static TownDTO toDTO(Town town) {
        return new TownDTO(
                town.getId(), town.getName(), town.getPostalCode(), town.getUpdatedBy(), town.getUpdatedAt());
    }
}

package com.digicheese.digi_v2.mappers;

import com.digicheese.digi_v2.dtos.SettingDTO;
import com.digicheese.digi_v2.models.Setting;
import com.digicheese.digi_v2.models.SettingCode;

public class SettingMapper {

    public static SettingDTO toDTO(Setting setting) {
        SettingCode code = setting.getCode();
        return new SettingDTO(
                code.name(),
                code.getLabel(),
                setting.getValue(),
                code.getMin(),
                code.getMax(),
                setting.getUpdatedBy(),
                setting.getUpdatedAt());
    }
}

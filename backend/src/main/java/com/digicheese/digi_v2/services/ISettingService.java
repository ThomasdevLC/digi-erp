package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.SettingDTO;
import com.digicheese.digi_v2.dtos.SettingInputDTO;
import com.digicheese.digi_v2.models.SettingCode;
import java.util.List;

public interface ISettingService {

    List<SettingDTO> getAll();

    int getValue(SettingCode code);

    SettingDTO update(String code, SettingInputDTO input);
}

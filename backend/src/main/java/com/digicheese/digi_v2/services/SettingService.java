package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.SettingDTO;
import com.digicheese.digi_v2.dtos.SettingInputDTO;
import com.digicheese.digi_v2.exceptions.BusinessRuleException;
import com.digicheese.digi_v2.exceptions.ResourceNotFoundException;
import com.digicheese.digi_v2.mappers.SettingMapper;
import com.digicheese.digi_v2.models.HistoryAction;
import com.digicheese.digi_v2.models.HistoryType;
import com.digicheese.digi_v2.models.Setting;
import com.digicheese.digi_v2.models.SettingCode;
import com.digicheese.digi_v2.repositories.SettingRepository;
import java.util.Arrays;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class SettingService implements ISettingService {

    private final SettingRepository settingRepository;
    private final IHistoryService historyService;

    public SettingService(SettingRepository settingRepository, IHistoryService historyService) {
        this.settingRepository = settingRepository;
        this.historyService = historyService;
    }

    @Override
    public List<SettingDTO> getAll() {
        return settingRepository.findAll(Sort.by("code")).stream()
                .map(SettingMapper::toDTO)
                .toList();
    }

    @Override
    public int getValue(SettingCode code) {
        return settingRepository.findByCode(code).orElseThrow().getValue();
    }

    @Override
    @Transactional
    public SettingDTO update(String code, SettingInputDTO input) {
        Setting setting = Arrays.stream(SettingCode.values())
                .filter(known -> known.name().equals(code))
                .findFirst()
                .flatMap(settingRepository::findByCode)
                .orElseThrow(() -> new ResourceNotFoundException("Aucun paramètre " + code));
        SettingCode settingCode = setting.getCode();

        if (input.value() < settingCode.getMin() || input.value() > settingCode.getMax()) {
            throw new BusinessRuleException(settingCode.getLabel() + " : la valeur doit être comprise entre "
                    + settingCode.getMin() + " et " + settingCode.getMax());
        }

        int previousValue = setting.getValue();
        if (previousValue != input.value()) {
            setting.setValue(input.value());
            settingRepository.saveAndFlush(setting);
            historyService.record(
                    HistoryType.SETTING,
                    setting.getId(),
                    HistoryAction.UPDATED,
                    settingCode.getLabel() + " : " + previousValue + " → " + input.value());
        }

        return SettingMapper.toDTO(setting);
    }
}

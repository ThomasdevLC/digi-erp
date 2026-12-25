package com.digicheese.digi_v2.controllers;

import com.digicheese.digi_v2.dtos.SettingDTO;
import com.digicheese.digi_v2.dtos.SettingInputDTO;
import com.digicheese.digi_v2.services.ISettingService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for business settings, available on /parametres and restricted to administrators.
 * The list is closed: settings can neither be created nor deleted.
 */
@RestController
@RequestMapping("/parametres")
@PreAuthorize("hasRole('ADMIN')")
public class SettingController implements SettingControllerSwaggerDoc {

    private final ISettingService settingService;

    public SettingController(ISettingService settingService) {
        this.settingService = settingService;
    }

    /**
     * Returns all the settings.
     *
     * @return the list of settings with their limits
     */
    @Override
    @GetMapping
    public List<SettingDTO> getAll() {
        return settingService.getAll();
    }

    /**
     * Changes the value of a setting.
     *
     * @param code code of the setting
     * @param input new value
     * @return the updated setting
     */
    @Override
    @PutMapping("/{code}")
    public SettingDTO update(@PathVariable String code, @Valid @RequestBody SettingInputDTO input) {
        return settingService.update(code, input);
    }
}

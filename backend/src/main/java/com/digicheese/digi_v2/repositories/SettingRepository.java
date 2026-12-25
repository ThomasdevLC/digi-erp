package com.digicheese.digi_v2.repositories;

import com.digicheese.digi_v2.models.Setting;
import com.digicheese.digi_v2.models.SettingCode;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SettingRepository extends JpaRepository<Setting, Integer> {

    Optional<Setting> findByCode(SettingCode code);
}

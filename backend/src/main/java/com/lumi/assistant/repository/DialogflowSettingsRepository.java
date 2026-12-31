package com.lumi.assistant.repository;

import com.lumi.assistant.entity.DialogflowSettings;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DialogflowSettingsRepository extends JpaRepository<DialogflowSettings, Long> {
    Optional<DialogflowSettings> findFirstByOrderBySettingIdAsc();
}

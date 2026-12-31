package com.lumi.assistant.repository;

import com.lumi.assistant.entity.DialogflowIntent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DialogflowIntentRepository extends JpaRepository<DialogflowIntent, Long> {
    Optional<DialogflowIntent> findByDisplayName(String displayName);
    boolean existsByDisplayName(String displayName);
    long countBySyncStatus(String syncStatus);
}

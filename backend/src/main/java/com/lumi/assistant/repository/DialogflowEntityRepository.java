package com.lumi.assistant.repository;

import com.lumi.assistant.entity.DialogflowEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DialogflowEntityRepository extends JpaRepository<DialogflowEntity, Long> {
    Optional<DialogflowEntity> findByDisplayName(String displayName);
    boolean existsByDisplayName(String displayName);
    long countBySyncStatus(String syncStatus);
}

package com.lumi.assistant.repository;

import com.lumi.assistant.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    Page<Notification> findByUserUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);
    List<Notification> findByUserUserIdAndReadFalseOrderByCreatedAtDesc(Long userId);
    long countByUserUserIdAndReadFalse(Long userId);
}

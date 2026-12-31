package com.lumi.assistant.repository;

import com.lumi.assistant.entity.Faq;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FaqRepository extends JpaRepository<Faq, Long> {
    List<Faq> findByServiceServiceIdAndPublishedTrueOrderByDisplayOrderAsc(Long serviceId);
    List<Faq> findByPublishedTrueOrderByDisplayOrderAsc();
    List<Faq> findByServiceServiceIdOrderByDisplayOrderAsc(Long serviceId);
}

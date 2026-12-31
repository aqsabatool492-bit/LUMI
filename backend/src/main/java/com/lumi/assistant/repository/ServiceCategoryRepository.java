package com.lumi.assistant.repository;

import com.lumi.assistant.entity.ServiceCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ServiceCategoryRepository extends JpaRepository<ServiceCategory, Long> {
    Optional<ServiceCategory> findBySlug(String slug);
    boolean existsByName(String name);
    boolean existsByNameIgnoreCase(String name);
    boolean existsBySlug(String slug);
    boolean existsBySlugIgnoreCase(String slug);
    List<ServiceCategory> findByActiveTrueOrderByDisplayOrderAsc();
}

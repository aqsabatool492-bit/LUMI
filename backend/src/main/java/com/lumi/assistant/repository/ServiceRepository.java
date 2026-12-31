package com.lumi.assistant.repository;

import com.lumi.assistant.entity.Service;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ServiceRepository extends JpaRepository<Service, Long> {

    Optional<Service> findBySlug(String slug);

    /**
     * Loads a service by slug with its category fetched in the same query.
     * Needed by the view-counter path: incrementViewCount() clears the
     * persistence context, so the category must already be initialized before
     * the update or mapping the response would fail with LazyInitializationException.
     */
    @Query("SELECT s FROM Service s JOIN FETCH s.category WHERE s.slug = :slug")
    Optional<Service> findBySlugWithCategory(@Param("slug") String slug);

    boolean existsBySlug(String slug);

    boolean existsBySlugIgnoreCase(String slug);

    boolean existsByName(String name);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameAndServiceIdNot(String name, Long serviceId);

    boolean existsByNameIgnoreCaseAndServiceIdNot(String name, Long serviceId);

    /**
     * Atomic view-counter increment (UPDATE ... SET view_count = view_count + 1).
     * Avoids the lost-update race of a Java read-modify-write when several
     * users open the same service concurrently.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Service s SET s.viewCount = s.viewCount + 1 WHERE s.serviceId = :serviceId")
    int incrementViewCount(@Param("serviceId") Long serviceId);

    List<Service> findByActiveTrueOrderByNameAsc();

    List<Service> findByCategoryCategoryIdAndActiveTrue(Long categoryId);

    /** All services in a category, active or not (used before deleting a category). */
    List<Service> findByCategoryCategoryId(Long categoryId);

    List<Service> findByFeaturedTrueAndActiveTrue();

    long countByActiveTrue();

    @Query("""
            SELECT s FROM Service s
            WHERE s.active = true
              AND (:categoryId IS NULL OR s.category.categoryId = :categoryId)
              AND (:q IS NULL OR LOCATE(LOWER(:q), LOWER(s.name)) > 0
                              OR LOCATE(LOWER(:q), LOWER(s.shortDesc)) > 0)
            """)
    Page<Service> searchActive(@Param("q") String q,
                               @Param("categoryId") Long categoryId,
                               Pageable pageable);
}

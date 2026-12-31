package com.lumi.assistant.repository;

import com.lumi.assistant.entity.Feedback;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {

    @EntityGraph(attributePaths = {"user"})
    Page<Feedback> findByUserUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    long countByStatus(String status);

    long countByCreatedAtBetween(LocalDateTime from, LocalDateTime to);

    @Query("SELECT AVG(f.rating) FROM Feedback f")
    Double averageRating();

    @Query("SELECT f.rating, COUNT(f) FROM Feedback f GROUP BY f.rating ORDER BY f.rating")
    List<Object[]> ratingDistribution();

    @EntityGraph(attributePaths = {"user"})
    @Query("""
            SELECT f FROM Feedback f
            WHERE (:status IS NULL OR f.status = :status)
              AND (:category IS NULL OR f.category = :category)
            """)
    Page<Feedback> search(@Param("status") String status,
                          @Param("category") String category,
                          Pageable pageable);
}

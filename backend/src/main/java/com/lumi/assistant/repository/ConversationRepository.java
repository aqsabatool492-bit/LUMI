package com.lumi.assistant.repository;

import com.lumi.assistant.entity.Conversation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface ConversationRepository extends JpaRepository<Conversation, Long> {

    Optional<Conversation> findBySessionId(String sessionId);

    Optional<Conversation> findByConversationIdAndUserUserId(Long conversationId, Long userId);

    long countByUserUserId(Long userId);

    long countByCreatedAtBetween(LocalDateTime from, LocalDateTime to);

    @Query("SELECT AVG(c.rating) FROM Conversation c WHERE c.rating IS NOT NULL")
    Double averageRating();

    @Query("""
            SELECT c FROM Conversation c
            WHERE c.user.userId = :userId
              AND (:q IS NULL OR LOCATE(LOWER(:q), LOWER(c.title)) > 0)
              AND (:from IS NULL OR c.createdAt >= :from)
              AND (:to IS NULL OR c.createdAt <= :to)
            """)
    Page<Conversation> searchForUser(@Param("userId") Long userId,
                                     @Param("q") String q,
                                     @Param("from") LocalDateTime from,
                                     @Param("to") LocalDateTime to,
                                     Pageable pageable);
}

package com.lumi.assistant.repository;

import com.lumi.assistant.entity.Ticket;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    Optional<Ticket> findByTicketNumber(String ticketNumber);

    /** Clears the optional conversation link so the conversation can be deleted. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Ticket t SET t.conversation = null WHERE t.conversation.conversationId = :conversationId")
    int detachConversation(@Param("conversationId") Long conversationId);

    Optional<Ticket> findByTicketIdAndUserUserId(Long ticketId, Long userId);

    long countByUserUserId(Long userId);

    long countByStatus(String status);

    long countByStatusIn(java.util.Collection<String> statuses);

    long countByPriority(String priority);

    long countByCreatedAtBetween(LocalDateTime from, LocalDateTime to);

    @EntityGraph(attributePaths = {"user", "assignedTo"})
    @Query("""
            SELECT t FROM Ticket t
            WHERE (:userId IS NULL OR t.user.userId = :userId)
              AND (:status IS NULL OR t.status = :status)
              AND (:priority IS NULL OR t.priority = :priority)
              AND (:q IS NULL OR LOCATE(LOWER(:q), LOWER(t.subject)) > 0
                              OR LOCATE(LOWER(:q), LOWER(t.ticketNumber)) > 0)
            """)
    Page<Ticket> search(@Param("userId") Long userId,
                        @Param("status") String status,
                        @Param("priority") String priority,
                        @Param("q") String q,
                        Pageable pageable);
}

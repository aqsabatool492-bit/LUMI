package com.lumi.assistant.repository;

import com.lumi.assistant.entity.Message;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Long> {
    List<Message> findByConversationConversationIdOrderByCreatedAtAsc(Long conversationId);
    @EntityGraph(attributePaths = {"conversation"})
    Page<Message> findByConversationConversationIdOrderByCreatedAtAsc(Long conversationId, Pageable pageable);
    long countByConversationConversationId(Long conversationId);
    long countByFallbackTrue();

    /** Removes every message of a conversation before the conversation row is deleted. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM Message m WHERE m.conversation.conversationId = :conversationId")
    int deleteByConversationId(@Param("conversationId") Long conversationId);
}

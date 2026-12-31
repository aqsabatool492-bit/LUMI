package com.lumi.assistant.repository;

import com.lumi.assistant.entity.TicketReply;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TicketReplyRepository extends JpaRepository<TicketReply, Long> {
    List<TicketReply> findByTicketTicketIdOrderByCreatedAtAsc(Long ticketId);
    List<TicketReply> findByTicketTicketIdAndInternalFalseOrderByCreatedAtAsc(Long ticketId);
}

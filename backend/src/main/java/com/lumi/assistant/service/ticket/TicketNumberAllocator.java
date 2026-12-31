package com.lumi.assistant.service.ticket;

import com.lumi.assistant.common.ResourceNotFoundException;
import com.lumi.assistant.dto.ticket.CreateTicketRequest;
import com.lumi.assistant.entity.Ticket;
import com.lumi.assistant.entity.User;
import com.lumi.assistant.repository.TicketRepository;
import com.lumi.assistant.repository.UserRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Inserts one ticket in its own brand-new transaction.
 *
 * <p>This is a separate Spring bean on purpose: {@code REQUIRES_NEW} is only
 * applied through the Spring proxy. {@code TicketService} calls this method
 * once per attempt, so a failed attempt rolls back its own transaction and the
 * next attempt starts from a clean, non-rollback-only transaction.</p>
 */
@Component
public class TicketNumberAllocator {

    private final TicketRepository ticketRepository;
    private final UserRepository userRepository;

    public TicketNumberAllocator(TicketRepository ticketRepository,
                                 UserRepository userRepository) {
        this.ticketRepository = ticketRepository;
        this.userRepository = userRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Ticket insert(Long userId, CreateTicketRequest req, String ticketNumber) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        Ticket t = new Ticket();
        t.setTicketNumber(ticketNumber);
        t.setUser(user);
        t.setSubject(req.getSubject().trim());
        t.setDescription(req.getDescription().trim());
        t.setCategory(req.getCategory().trim());
        t.setPriority(req.getPriority() == null ? "MEDIUM" : req.getPriority());
        t.setSource(req.getSource() == null ? "WEB" : req.getSource());
        t.setStatus("OPEN");
        t.setEscalated(Boolean.FALSE);
        return ticketRepository.saveAndFlush(t);
    }
}

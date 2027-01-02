package com.lumi.assistant.service.conversation;

import com.lumi.assistant.common.ResourceNotFoundException;
import com.lumi.assistant.dialogflow.DialogflowCallException;
import com.lumi.assistant.dialogflow.DialogflowClient;
import com.lumi.assistant.dialogflow.DialogflowNotConfiguredException;
import com.lumi.assistant.dialogflow.DialogflowResult;
import com.lumi.assistant.dto.common.PageResponse;
import com.lumi.assistant.dto.conversation.ConversationResponse;
import com.lumi.assistant.dto.conversation.CreateConversationRequest;
import com.lumi.assistant.dto.conversation.MessageResponse;
import com.lumi.assistant.dto.conversation.RateConversationRequest;
import com.lumi.assistant.dto.conversation.SendMessageRequest;
import com.lumi.assistant.entity.Conversation;
import com.lumi.assistant.entity.Message;
import com.lumi.assistant.entity.User;
import com.lumi.assistant.repository.ConversationRepository;
import com.lumi.assistant.repository.MessageRepository;
import com.lumi.assistant.repository.TicketRepository;
import com.lumi.assistant.repository.UserRepository;
import com.lumi.assistant.service.audit.AuditActor;
import com.lumi.assistant.service.audit.AuditService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.List;

/**
 * Conversation and message business logic (Phase 3C).
 *
 * <p>Every read/mutation is scoped to the authenticated user id; another user's
 * conversation is reported as not found (never forbidden) so ids cannot be
 * probed. Assistant replies come from the server-side {@link DialogflowClient}
 * only — the browser never talks to Google. When Dialogflow is not configured
 * the service stores an explicit "assistant unavailable" fallback message and
 * never fabricates an answer.</p>
 */
@Service
public class ConversationService {

    private static final Logger log = LoggerFactory.getLogger(ConversationService.class);

    private static final int MAX_PAGE_SIZE = 50;
    private static final String MODULE = "CONVERSATION";
    private static final String SENDER_USER = "USER";
    private static final String SENDER_ASSISTANT = "ASSISTANT";
    private static final String SENDER_SYSTEM = "SYSTEM";

    /** Stored when Dialogflow is not configured — never a fabricated answer. */
    static final String NOT_CONFIGURED_MESSAGE =
            "The assistant is not available right now: Dialogflow is not configured on the server. "
            + "Please try again later or contact support.";

    /** Stored when the Dialogflow call fails at the transport level. */
    static final String CALL_FAILED_MESSAGE =
            "The assistant could not be reached right now. Please try again in a moment.";

    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final TicketRepository ticketRepository;
    private final UserRepository userRepository;
    private final DialogflowClient dialogflowClient;
    private final AuditService auditService;
    private final SecureRandom random = new SecureRandom();

    public ConversationService(ConversationRepository conversationRepository,
                               MessageRepository messageRepository,
                               TicketRepository ticketRepository,
                               UserRepository userRepository,
                               DialogflowClient dialogflowClient,
                               AuditService auditService) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.ticketRepository = ticketRepository;
        this.userRepository = userRepository;
        this.dialogflowClient = dialogflowClient;
        this.auditService = auditService;
    }

    // ------------------------------------------------------------- conversations

    @Transactional
    public ConversationResponse create(Long userId, CreateConversationRequest req, AuditActor actor) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        Conversation c = new Conversation();
        c.setUser(user);
        c.setSessionId(generateSessionId());
        String title = req == null ? null : req.getTitle();
        c.setTitle(title == null || title.isBlank() ? "New conversation" : title.trim());
        c.setSaved(Boolean.FALSE);
        c.setArchived(Boolean.FALSE);
        c.setMessageCount(0);
        c = conversationRepository.save(c);
        auditService.success(actor, "CONVERSATION_CREATE", MODULE, "Conversation",
                c.getConversationId(), "Started a conversation");
        return ConversationResponse.from(c);
    }

    @Transactional(readOnly = true)
    public PageResponse<ConversationResponse> listMine(Long userId, String q, int page, int size) {
        Pageable pageable = pageable(page, size);
        Page<Conversation> result = conversationRepository.searchForUser(
                userId, blankToNull(q), null, null, pageable);
        return PageResponse.of(result, ConversationResponse::from);
    }

    @Transactional(readOnly = true)
    public ConversationResponse getMine(Long userId, Long conversationId) {
        return ConversationResponse.from(requireOwned(userId, conversationId));
    }

    @Transactional
    public ConversationResponse rename(Long userId, Long conversationId, String title, AuditActor actor) {
        Conversation c = requireOwned(userId, conversationId);
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Title is required");
        }
        c.setTitle(title.trim().length() > 200 ? title.trim().substring(0, 200) : title.trim());
        auditService.success(actor, "CONVERSATION_RENAME", MODULE, "Conversation",
                conversationId, "Renamed a conversation");
        return ConversationResponse.from(c);
    }

    @Transactional
    public ConversationResponse setArchived(Long userId, Long conversationId, boolean archived, AuditActor actor) {
        Conversation c = requireOwned(userId, conversationId);
        c.setArchived(archived);
        auditService.success(actor, archived ? "CONVERSATION_ARCHIVE" : "CONVERSATION_UNARCHIVE",
                MODULE, "Conversation", conversationId,
                archived ? "Archived a conversation" : "Restored a conversation");
        return ConversationResponse.from(c);
    }

    @Transactional
    public ConversationResponse setSaved(Long userId, Long conversationId, boolean saved, AuditActor actor) {
        Conversation c = requireOwned(userId, conversationId);
        c.setSaved(saved);
        auditService.success(actor, saved ? "CONVERSATION_SAVE" : "CONVERSATION_UNSAVE",
                MODULE, "Conversation", conversationId,
                saved ? "Saved a conversation" : "Removed a conversation from saved");
        return ConversationResponse.from(c);
    }

    @Transactional
    public ConversationResponse rate(Long userId, Long conversationId,
                                     RateConversationRequest req, AuditActor actor) {
        Conversation c = requireOwned(userId, conversationId);
        c.setRating(req.getRating());
        c.setRatingComment(req.getComment() == null ? null : req.getComment().trim());
        auditService.success(actor, "CONVERSATION_RATE", MODULE, "Conversation",
                conversationId, "Rated a conversation");
        return ConversationResponse.from(c);
    }

    @Transactional
    public void delete(Long userId, Long conversationId, AuditActor actor) {
        Conversation c = requireOwned(userId, conversationId);
        // Messages and tickets reference the conversation; remove the messages
        // and detach any ticket link first so the delete never violates a FK.
        messageRepository.deleteByConversationId(conversationId);
        ticketRepository.detachConversation(conversationId);
        conversationRepository.delete(c);
        auditService.success(actor, "CONVERSATION_DELETE", MODULE, "Conversation",
                conversationId, "Deleted a conversation");
    }

    // ------------------------------------------------------------------ messages

    @Transactional(readOnly = true)
    public PageResponse<MessageResponse> listMessages(Long userId, Long conversationId, int page, int size) {
        requireOwned(userId, conversationId);
        Pageable pageable = PageRequest.of(Math.max(page, 0),
                Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.ASC, "createdAt"));
        Page<Message> result =
                messageRepository.findByConversationConversationIdOrderByCreatedAtAsc(conversationId, pageable);
        return PageResponse.of(result, MessageResponse::from);
    }

    /**
     * Persists the user's message, asks Dialogflow for a reply and persists the
     * assistant's message. The assistant reply is never fabricated: when
     * Dialogflow is not configured or the call fails, an explicit fallback
     * message is stored and flagged as a fallback.
     */
    @Transactional
    public MessageResponse sendMessage(Long userId, Long conversationId,
                                       SendMessageRequest req, AuditActor actor) {
        Conversation c = requireOwned(userId, conversationId);
        String text = req.getMessage().trim();

        Message userMessage = new Message();
        userMessage.setConversation(c);
        userMessage.setSender(SENDER_USER);
        userMessage.setContent(text);
        userMessage.setFallback(Boolean.FALSE);
        messageRepository.save(userMessage);

        Message assistantMessage = new Message();
        assistantMessage.setConversation(c);
        assistantMessage.setSender(SENDER_ASSISTANT);

        try {
            DialogflowResult result = dialogflowClient.detectIntent(c.getSessionId(), text);
            String reply = result.fulfillmentText();
            if (reply == null || reply.isBlank()) {
                reply = "I did not have a response for that. Could you rephrase?";
            }
            assistantMessage.setContent(reply);
            assistantMessage.setIntentName(result.intentName());
            assistantMessage.setConfidence(BigDecimal.valueOf(result.confidence())
                    .setScale(4, RoundingMode.HALF_UP));
            assistantMessage.setFallback(result.fallback());
        } catch (DialogflowNotConfiguredException ex) {
            assistantMessage.setContent(NOT_CONFIGURED_MESSAGE);
            assistantMessage.setFallback(Boolean.TRUE);
        } catch (DialogflowCallException ex) {
            log.warn("Dialogflow call failed for conversation {}: {}", conversationId, ex.getMessage());
            assistantMessage.setContent(CALL_FAILED_MESSAGE);
            assistantMessage.setFallback(Boolean.TRUE);
        } catch (RuntimeException ex) {
            // Any unexpected client failure must still preserve the user's
            // message and return an explicit fallback — never a fabricated answer.
            log.warn("Unexpected Dialogflow failure for conversation {}: {}",
                    conversationId, ex.getClass().getSimpleName());
            assistantMessage.setContent(CALL_FAILED_MESSAGE);
            assistantMessage.setFallback(Boolean.TRUE);
        }

        messageRepository.save(assistantMessage);

        c.setMessageCount((c.getMessageCount() == null ? 0 : c.getMessageCount()) + 2);
        c.setLastMessageAt(LocalDateTime.now());
        if ("New conversation".equals(c.getTitle()) && text.length() > 0) {
            c.setTitle(text.length() > 60 ? text.substring(0, 60) : text);
        }

        auditService.success(actor, "MESSAGE_SEND", MODULE, "Conversation",
                conversationId, "Sent a message to the assistant");
        return MessageResponse.from(assistantMessage);
    }

    // ------------------------------------------------------------------- helpers

    private Conversation requireOwned(Long userId, Long conversationId) {
        return conversationRepository.findByConversationIdAndUserUserId(conversationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Conversation", conversationId));
    }

    private static Pageable pageable(int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        return PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "updatedAt"));
    }

    private String generateSessionId() {
        byte[] bytes = new byte[16];
        random.nextBytes(bytes);
        return "lumi-" + HexFormat.of().formatHex(bytes);
    }

    private static String blankToNull(String value) {
        if (value == null) return null;
        String t = value.trim();
        return t.isEmpty() ? null : t;
    }
}

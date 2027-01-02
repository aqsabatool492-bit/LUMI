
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
import java.util.Locale;

@Service
public class ConversationService {

    private static final Logger log = LoggerFactory.getLogger(ConversationService.class);

    private static final int MAX_PAGE_SIZE = 50;
    private static final String MODULE = "CONVERSATION";
    private static final String SENDER_USER = "USER";
    private static final String SENDER_ASSISTANT = "ASSISTANT";

    static final String NOT_CONFIGURED_MESSAGE =
            "The assistant is not available right now: Dialogflow is not configured on the server. "
            + "Please try again later or contact support.";

    static final String CALL_FAILED_MESSAGE =
            "The assistant could not be reached right now. Please try again in a moment.";

    private static final String DOMAIN_MISMATCH_MESSAGE =
            "That question appears to belong to a different service domain. "
            + "Please select the appropriate domain and start a new conversation.";

    private static final String UNKNOWN_INTENT_MESSAGE =
            "I could not identify a suitable response in this service domain. "
            + "Please rephrase your question or try a different question.";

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

        String domain = req == null ? null : req.getDomain();
        c.setDomain(normalizeDomain(domain));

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

            String intentName = result.intentName();

            if (!isIntentAllowed(c.getDomain(), intentName)) {
                log.info("Rejected Dialogflow intent '{}' for domain '{}' in conversation {}",
                        intentName, c.getDomain(), conversationId);

                assistantMessage.setContent(
                        isKnownIntent(intentName)
                                ? DOMAIN_MISMATCH_MESSAGE
                                : UNKNOWN_INTENT_MESSAGE
                );
                assistantMessage.setIntentName(intentName);
                assistantMessage.setConfidence(BigDecimal.valueOf(result.confidence())
                        .setScale(4, RoundingMode.HALF_UP));
                assistantMessage.setFallback(Boolean.TRUE);
            } else {
                String reply = result.fulfillmentText();
                if (reply == null || reply.isBlank()) {
                    reply = "I did not have a response for that. Could you rephrase?";
                }

                assistantMessage.setContent(reply);
                assistantMessage.setIntentName(intentName);
                assistantMessage.setConfidence(BigDecimal.valueOf(result.confidence())
                        .setScale(4, RoundingMode.HALF_UP));
                assistantMessage.setFallback(result.fallback());
            }

        } catch (DialogflowNotConfiguredException ex) {
            assistantMessage.setContent(NOT_CONFIGURED_MESSAGE);
            assistantMessage.setFallback(Boolean.TRUE);

        } catch (DialogflowCallException ex) {
            log.warn("Dialogflow call failed for conversation {}: {}", conversationId, ex.getMessage());
            assistantMessage.setContent(CALL_FAILED_MESSAGE);
            assistantMessage.setFallback(Boolean.TRUE);

        } catch (RuntimeException ex) {
            log.warn("Unexpected Dialogflow failure for conversation {}: {}",
                    conversationId, ex.getClass().getSimpleName());
            assistantMessage.setContent(CALL_FAILED_MESSAGE);
            assistantMessage.setFallback(Boolean.TRUE);
        }

        messageRepository.save(assistantMessage);

        c.setMessageCount((c.getMessageCount() == null ? 0 : c.getMessageCount()) + 2);
        c.setLastMessageAt(LocalDateTime.now());

        if ("New conversation".equals(c.getTitle()) && !text.isEmpty()) {
            c.setTitle(text.length() > 60 ? text.substring(0, 60) : text);
        }

        auditService.success(actor, "MESSAGE_SEND", MODULE, "Conversation",
                conversationId, "Sent a message to the assistant");

        return MessageResponse.from(assistantMessage);
    }

    // --------------------------------------------------------- domain validation

    private static boolean isIntentAllowed(String domain, String intentName) {
        if (intentName == null || intentName.isBlank()) {
            return false;
        }

        String intent = intentName.trim().toLowerCase(Locale.ROOT);
        String selectedDomain = normalizeDomain(domain);

        // Common intents available in every domain.
        if (intent.equals("default welcome intent")
                || intent.equals("default fallback intent")
                || intent.equals("greeting")
                || intent.equals("goodbye")
                || intent.startsWith("emergency.")
                || intent.startsWith("safety.")
                || intent.startsWith("welfare.")) {
            return true;
        }

        // Domain-specific fallback intents.
        if (intent.equals("fallback - banking")) {
            return "BANKING_PAYMENTS".equals(selectedDomain);
        }
        if (intent.equals("fallback - citizen services")) {
            return "CITIZEN_SERVICES".equals(selectedDomain);
        }
        if (intent.equals("fallback - education")) {
            return "UNIVERSITY_SERVICES".equals(selectedDomain);
        }
        if (intent.equals("fallback - it support")) {
            return "IT_SUPPORT".equals(selectedDomain);
        }

        switch (selectedDomain) {
            case "CITIZEN_SERVICES":
                return startsWithAny(intent,
                        "bill.", "birth.", "cnic.", "complaint.", "domicile.",
                        "license.", "office.", "passport.", "police.");

            case "UNIVERSITY_SERVICES":
                return intent.startsWith("edu.");

            case "IT_SUPPORT":
                return intent.startsWith("it.");

            case "BANKING_PAYMENTS":
                return intent.startsWith("bank.");

            default:
                return false;
        }
    }

    private static boolean isKnownIntent(String intentName) {
        if (intentName == null || intentName.isBlank()) {
            return false;
        }

        String intent = intentName.trim().toLowerCase(Locale.ROOT);

        return intent.startsWith("bill.")
                || intent.startsWith("birth.")
                || intent.startsWith("cnic.")
                || intent.startsWith("complaint.")
                || intent.startsWith("domicile.")
                || intent.startsWith("license.")
                || intent.startsWith("office.")
                || intent.startsWith("passport.")
                || intent.startsWith("police.")
                || intent.startsWith("edu.")
                || intent.startsWith("it.")
                || intent.startsWith("bank.");
    }

    private static boolean startsWithAny(String value, String... prefixes) {
        for (String prefix : prefixes) {
            if (value.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------- helpers

    private static String normalizeDomain(String domain) {
        if (domain == null || domain.isBlank()) {
            return "IT_SUPPORT";
        }

        String normalized = domain.trim().toUpperCase(Locale.ROOT);

        if (!List.of(
                "CITIZEN_SERVICES",
                "UNIVERSITY_SERVICES",
                "IT_SUPPORT",
                "BANKING_PAYMENTS"
        ).contains(normalized)) {
            throw new IllegalArgumentException("Invalid conversation domain");
        }

        return normalized;
    }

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

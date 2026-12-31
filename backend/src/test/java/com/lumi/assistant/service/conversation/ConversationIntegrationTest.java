package com.lumi.assistant.service.conversation;

import com.lumi.assistant.common.ResourceNotFoundException;
import com.lumi.assistant.dialogflow.DialogflowClient;
import com.lumi.assistant.dialogflow.DialogflowNotConfiguredException;
import com.lumi.assistant.dto.conversation.ConversationResponse;
import com.lumi.assistant.dto.conversation.SendMessageRequest;
import com.lumi.assistant.entity.Conversation;
import com.lumi.assistant.entity.Message;
import com.lumi.assistant.entity.User;
import com.lumi.assistant.repository.ConversationRepository;
import com.lumi.assistant.repository.MessageRepository;
import com.lumi.assistant.repository.UserRepository;
import com.lumi.assistant.service.audit.AuditActor;
import com.lumi.assistant.service.audit.AuditService;
import com.lumi.assistant.service.audit.AuditWriter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * H2 (MODE=Oracle) integration tests for ConversationService against real JPA
 * queries. Dialogflow is mocked — these do NOT exercise Oracle 19c or Google.
 */
@DataJpaTest
@Import({ConversationService.class, AuditService.class, AuditWriter.class})
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:conversation_it;MODE=Oracle;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect"
})
@Transactional
class ConversationIntegrationTest {

    @Autowired ConversationService service;
    @Autowired ConversationRepository conversationRepository;
    @Autowired MessageRepository messageRepository;
    @Autowired UserRepository userRepository;

    @MockBean DialogflowClient dialogflowClient;

    User alice;
    User bob;

    @BeforeEach
    void seed() {
        messageRepository.deleteAll();
        conversationRepository.deleteAll();
        userRepository.deleteAll();
        alice = user("alice@example.com", "Alice");
        bob = user("bob@example.com", "Bob");
    }

    private User user(String email, String name) {
        User u = new User();
        u.setEmail(email);
        u.setFullName(name);
        u.setPasswordHash("x");
        u.setActive(true);
        u.setEmailVerified(false);
        return userRepository.save(u);
    }

    @Test
    void conversationIsScopedToOwner() {
        ConversationResponse created = service.create(alice.getUserId(), null,
                AuditActor.of(alice.getUserId(), alice.getEmail()));
        assertThrows(ResourceNotFoundException.class,
                () -> service.getMine(bob.getUserId(), created.getConversationId()));
        assertThrows(ResourceNotFoundException.class,
                () -> service.listMessages(bob.getUserId(), created.getConversationId(), 0, 20));
    }

    @Test
    void deleteRemovesMessagesSoForeignKeyDoesNotBlock() {
        ConversationResponse created = service.create(alice.getUserId(), null,
                AuditActor.of(alice.getUserId(), alice.getEmail()));
        when(dialogflowClient.detectIntent(any(), any()))
                .thenThrow(new DialogflowNotConfiguredException("not configured"));
        SendMessageRequest req = new SendMessageRequest();
        req.setMessage("hello");
        service.sendMessage(alice.getUserId(), created.getConversationId(), req,
                AuditActor.of(alice.getUserId(), alice.getEmail()));
        assertEquals(2, messageRepository
                .findByConversationConversationIdOrderByCreatedAtAsc(created.getConversationId()).size());

        service.delete(alice.getUserId(), created.getConversationId(),
                AuditActor.of(alice.getUserId(), alice.getEmail()));

        assertTrue(conversationRepository.findById(created.getConversationId()).isEmpty());
        assertEquals(0, messageRepository
                .findByConversationConversationIdOrderByCreatedAtAsc(created.getConversationId()).size());
    }

    @Test
    void sendMessagePersistsBothMessagesAndFallbackWhenNotConfigured() {
        ConversationResponse created = service.create(alice.getUserId(), null,
                AuditActor.of(alice.getUserId(), alice.getEmail()));
        when(dialogflowClient.detectIntent(any(), any()))
                .thenThrow(new DialogflowNotConfiguredException("not configured"));

        SendMessageRequest req = new SendMessageRequest();
        req.setMessage("hello");
        var reply = service.sendMessage(alice.getUserId(), created.getConversationId(), req,
                AuditActor.of(alice.getUserId(), alice.getEmail()));

        assertEquals(Boolean.TRUE, reply.getFallback());
        assertEquals(ConversationService.NOT_CONFIGURED_MESSAGE, reply.getContent());

        Conversation reloaded = conversationRepository
                .findById(created.getConversationId()).orElseThrow();
        assertEquals(2, reloaded.getMessageCount());
        assertEquals(2, messageRepository
                .findByConversationConversationIdOrderByCreatedAtAsc(created.getConversationId()).size());
    }

    @Test
    void sendMessagePersistsUserMessageAndFallbackOnUnexpectedDialogflowError() {
        ConversationResponse created = service.create(alice.getUserId(), null,
                AuditActor.of(alice.getUserId(), alice.getEmail()));
        when(dialogflowClient.detectIntent(any(), any()))
                .thenThrow(new IllegalStateException("unexpected client failure"));

        SendMessageRequest req = new SendMessageRequest();
        req.setMessage("my original question");
        var reply = service.sendMessage(alice.getUserId(), created.getConversationId(), req,
                AuditActor.of(alice.getUserId(), alice.getEmail()));

        assertEquals(Boolean.TRUE, reply.getFallback());
        assertEquals(ConversationService.CALL_FAILED_MESSAGE, reply.getContent());

        var stored = messageRepository
                .findByConversationConversationIdOrderByCreatedAtAsc(created.getConversationId());
        assertEquals(2, stored.size());
        assertEquals("USER", stored.get(0).getSender());
        assertEquals("my original question", stored.get(0).getContent());
        assertEquals("ASSISTANT", stored.get(1).getSender());
        assertEquals(ConversationService.CALL_FAILED_MESSAGE, stored.get(1).getContent());
        assertEquals(Boolean.TRUE, stored.get(1).getFallback());

        Conversation reloaded = conversationRepository
                .findById(created.getConversationId()).orElseThrow();
        assertEquals(2, reloaded.getMessageCount());
    }
}

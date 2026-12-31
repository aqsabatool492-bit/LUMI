package com.lumi.assistant.service.conversation;

import com.lumi.assistant.common.ResourceNotFoundException;
import com.lumi.assistant.dialogflow.DialogflowCallException;
import com.lumi.assistant.dialogflow.DialogflowClient;
import com.lumi.assistant.dialogflow.DialogflowNotConfiguredException;
import com.lumi.assistant.dialogflow.DialogflowResult;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ConversationServiceTest {

    @Mock ConversationRepository conversationRepository;
    @Mock MessageRepository messageRepository;
    @Mock TicketRepository ticketRepository;
    @Mock UserRepository userRepository;
    @Mock DialogflowClient dialogflowClient;
    @Mock AuditService auditService;

    ConversationService service;

    User alice;
    Conversation conv;

    @BeforeEach
    void setUp() {
        service = new ConversationService(conversationRepository, messageRepository,
                ticketRepository, userRepository, dialogflowClient, auditService);
        alice = new User();
        alice.setUserId(7L);
        alice.setEmail("alice@example.com");
        conv = new Conversation();
        conv.setConversationId(5L);
        conv.setUser(alice);
        conv.setSessionId("lumi-abc");
        conv.setTitle("New conversation");
        conv.setMessageCount(0);
    }

    private SendMessageRequest req(String text) {
        SendMessageRequest r = new SendMessageRequest();
        r.setMessage(text);
        return r;
    }

    @Test
    void sendMessageStoresUserAndAssistantMessagesFromDialogflow() {
        when(conversationRepository.findByConversationIdAndUserUserId(5L, 7L))
                .thenReturn(Optional.of(conv));
        when(dialogflowClient.detectIntent("lumi-abc", "hello"))
                .thenReturn(new DialogflowResult("Greeting", 0.95, "Hi there", false,
                        "greet", Map.of()));
        when(messageRepository.save(any(Message.class))).thenAnswer(i -> i.getArgument(0));

        var out = service.sendMessage(7L, 5L, req("hello"),
                AuditActor.of(7L, "alice@example.com"));

        assertEquals("Hi there", out.getContent());
        assertEquals("Greeting", out.getIntentName());
        assertEquals(Boolean.FALSE, out.getFallback());
        ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
        verify(messageRepository, times(2)).save(captor.capture());
        assertEquals("USER", captor.getAllValues().get(0).getSender());
        assertEquals("ASSISTANT", captor.getAllValues().get(1).getSender());
        assertEquals(2, conv.getMessageCount());
    }

    @Test
    void sendMessageWhenDialogflowNotConfiguredStoresExplicitFallback() {
        when(conversationRepository.findByConversationIdAndUserUserId(5L, 7L))
                .thenReturn(Optional.of(conv));
        when(dialogflowClient.detectIntent(any(), any()))
                .thenThrow(new DialogflowNotConfiguredException("not configured"));
        when(messageRepository.save(any(Message.class))).thenAnswer(i -> i.getArgument(0));

        var out = service.sendMessage(7L, 5L, req("hello"),
                AuditActor.of(7L, "alice@example.com"));

        assertEquals(ConversationService.NOT_CONFIGURED_MESSAGE, out.getContent());
        assertEquals(Boolean.TRUE, out.getFallback());
        assertNull(out.getIntentName());
    }

    @Test
    void sendMessageWhenDialogflowCallFailsStoresFallback() {
        when(conversationRepository.findByConversationIdAndUserUserId(5L, 7L))
                .thenReturn(Optional.of(conv));
        when(dialogflowClient.detectIntent(any(), any()))
                .thenThrow(new DialogflowCallException("boom", new RuntimeException()));
        when(messageRepository.save(any(Message.class))).thenAnswer(i -> i.getArgument(0));

        var out = service.sendMessage(7L, 5L, req("hello"),
                AuditActor.of(7L, "alice@example.com"));

        assertEquals(ConversationService.CALL_FAILED_MESSAGE, out.getContent());
        assertEquals(Boolean.TRUE, out.getFallback());
    }

    @Test
    void sendMessageWhenDialogflowThrowsUnexpectedErrorStoresFallback() {
        when(conversationRepository.findByConversationIdAndUserUserId(5L, 7L))
                .thenReturn(Optional.of(conv));
        when(dialogflowClient.detectIntent(any(), any()))
                .thenThrow(new IllegalStateException("unexpected"));
        when(messageRepository.save(any(Message.class))).thenAnswer(i -> i.getArgument(0));

        var out = service.sendMessage(7L, 5L, req("hello"),
                AuditActor.of(7L, "alice@example.com"));

        assertEquals(ConversationService.CALL_FAILED_MESSAGE, out.getContent());
        assertEquals(Boolean.TRUE, out.getFallback());
    }

    @Test
    void otherUsersConversationIsNotFound() {
        when(conversationRepository.findByConversationIdAndUserUserId(5L, 7L))
                .thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,
                () -> service.getMine(7L, 5L));
        assertThrows(ResourceNotFoundException.class,
                () -> service.sendMessage(7L, 5L, req("hi"),
                        AuditActor.of(7L, "alice@example.com")));
        verifyNoInteractions(dialogflowClient);
    }

    @Test
    void createConversationGeneratesSessionId() {
        when(userRepository.findById(7L)).thenReturn(Optional.of(alice));
        when(conversationRepository.save(any(Conversation.class)))
                .thenAnswer(i -> i.getArgument(0));

        var out = service.create(7L, null, AuditActor.of(7L, "alice@example.com"));

        assertNotNull(out.getSessionId());
        assertTrue(out.getSessionId().startsWith("lumi-"));
        assertEquals("New conversation", out.getTitle());
    }
}

package com.lumi.assistant.web;

import com.lumi.assistant.dto.auth.ChangePasswordRequest;
import com.lumi.assistant.dto.auth.LoginRequest;
import com.lumi.assistant.dto.auth.RegisterRequest;
import com.lumi.assistant.dto.conversation.RateConversationRequest;
import com.lumi.assistant.dto.conversation.RenameConversationRequest;
import com.lumi.assistant.dto.conversation.SendMessageRequest;
import com.lumi.assistant.dto.feedback.CreateFeedbackRequest;
import com.lumi.assistant.dto.feedback.FeedbackRespondRequest;
import com.lumi.assistant.dto.ticket.AssignTicketRequest;
import com.lumi.assistant.dto.ticket.CreateTicketRequest;
import com.lumi.assistant.dto.ticket.TicketReplyRequest;
import com.lumi.assistant.dto.ticket.UpdateTicketStatusRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Validation matrix for request DTOs. Uses the real Bean Validation provider
 * (Hibernate Validator) — no database involved.
 */
@SpringBootTest(classes = com.lumi.assistant.LumiApplication.class)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:dto_matrix;MODE=Oracle;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "lumi.jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA",
        "lumi.rate-limit.enabled=false"
})
class DtoConstraintMatrixTest {

    @Autowired
    private Validator validator;

    private <T> Set<ConstraintViolation<T>> validate(T dto) {
        return validator.validate(dto);
    }

    @Test
    void registerRequestRejectsBlankAndWeakValues() {
        RegisterRequest r = new RegisterRequest();
        assertFalse(validate(r).isEmpty());

        r.setFullName("A");
        r.setEmail("not-an-email");
        r.setPassword("short");
        Set<ConstraintViolation<RegisterRequest>> v = validate(r);
        assertTrue(v.stream().anyMatch(x -> x.getPropertyPath().toString().equals("fullName")));
        assertTrue(v.stream().anyMatch(x -> x.getPropertyPath().toString().equals("email")));
        assertTrue(v.stream().anyMatch(x -> x.getPropertyPath().toString().equals("password")));
    }

    @Test
    void loginRequestRequiresEmailAndPassword() {
        LoginRequest r = new LoginRequest();
        assertFalse(validate(r).isEmpty());
        r.setEmail("user@example.com");
        r.setPassword("secret");
        assertTrue(validate(r).isEmpty());
    }

    @Test
    void changePasswordRequiresStrongNewPassword() {
        ChangePasswordRequest r = new ChangePasswordRequest();
        r.setCurrentPassword("old");
        r.setNewPassword("weak");
        assertTrue(validate(r).stream()
                .anyMatch(x -> x.getPropertyPath().toString().equals("newPassword")));
    }

    @Test
    void createTicketRejectsBadPriorityAndSource() {
        CreateTicketRequest r = new CreateTicketRequest();
        r.setSubject("s");
        r.setDescription("d");
        r.setCategory("GENERAL");
        r.setPriority("SUPER");
        r.setSource("CARRIER_PIGEON");
        Set<ConstraintViolation<CreateTicketRequest>> v = validate(r);
        assertTrue(v.stream().anyMatch(x -> x.getPropertyPath().toString().equals("priority")));
        assertTrue(v.stream().anyMatch(x -> x.getPropertyPath().toString().equals("source")));
    }

    @Test
    void ticketReplyAndStatusAndAssignAreValidated() {
        assertFalse(validate(new TicketReplyRequest()).isEmpty());

        UpdateTicketStatusRequest s = new UpdateTicketStatusRequest();
        s.setStatus("BOGUS");
        assertFalse(validate(s).isEmpty());

        AssignTicketRequest a = new AssignTicketRequest();
        assertFalse(validate(a).isEmpty());
    }

    @Test
    void conversationDtosAreValidated() {
        assertFalse(validate(new SendMessageRequest()).isEmpty());
        assertFalse(validate(new RenameConversationRequest()).isEmpty());

        RateConversationRequest r = new RateConversationRequest();
        r.setRating(9);
        assertFalse(validate(r).isEmpty());
        r.setRating(5);
        assertTrue(validate(r).isEmpty());
    }

    @Test
    void feedbackDtosAreValidated() {
        CreateFeedbackRequest c = new CreateFeedbackRequest();
        c.setCategory("NOPE");
        c.setSubject("s");
        c.setMessage("m");
        c.setRating(0);
        Set<ConstraintViolation<CreateFeedbackRequest>> v = validate(c);
        assertTrue(v.stream().anyMatch(x -> x.getPropertyPath().toString().equals("category")));
        assertTrue(v.stream().anyMatch(x -> x.getPropertyPath().toString().equals("rating")));

        FeedbackRespondRequest resp = new FeedbackRespondRequest();
        resp.setResponse("ok");
        resp.setStatus("BOGUS");
        assertFalse(validate(resp).isEmpty());
    }
}

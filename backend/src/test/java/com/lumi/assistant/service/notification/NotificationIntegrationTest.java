package com.lumi.assistant.service.notification;

import com.lumi.assistant.common.ResourceNotFoundException;
import com.lumi.assistant.entity.Notification;
import com.lumi.assistant.entity.User;
import com.lumi.assistant.repository.NotificationRepository;
import com.lumi.assistant.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * H2 (MODE=Oracle) integration tests for NotificationService: every query and
 * mutation must be scoped to the authenticated user id. These do NOT exercise
 * Oracle 19c.
 */
@DataJpaTest
@Import(NotificationService.class)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:notification_it;MODE=Oracle;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect"
})
@Transactional
class NotificationIntegrationTest {

    @Autowired NotificationService service;
    @Autowired NotificationRepository notificationRepository;
    @Autowired UserRepository userRepository;

    User alice;
    User bob;

    @BeforeEach
    void seed() {
        notificationRepository.deleteAll();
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
    void listOnlyReturnsOwnNotifications() {
        service.createForUser(alice.getUserId(), "A1", "m", "INFO", null);
        service.createForUser(alice.getUserId(), "A2", "m", "INFO", null);
        service.createForUser(bob.getUserId(), "B1", "m", "INFO", null);

        assertEquals(2, service.listForUser(alice.getUserId(), 0, 10).getTotalElements());
        assertEquals(1, service.listForUser(bob.getUserId(), 0, 10).getTotalElements());
        assertEquals(2, service.countUnread(alice.getUserId()));
        assertEquals(1, service.countUnread(bob.getUserId()));
    }

    @Test
    void anotherUserCannotMarkReadOrDelete() {
        var own = service.createForUser(alice.getUserId(), "A1", "m", "INFO", null);
        assertThrows(ResourceNotFoundException.class,
                () -> service.markRead(bob.getUserId(), own.getNotificationId()));
        assertThrows(ResourceNotFoundException.class,
                () -> service.delete(bob.getUserId(), own.getNotificationId()));

        Notification reloaded = notificationRepository.findById(own.getNotificationId()).orElseThrow();
        assertEquals(Boolean.FALSE, reloaded.getRead());
    }

    @Test
    void markAllReadOnlyTouchesOwnRows() {
        service.createForUser(alice.getUserId(), "A1", "m", "INFO", null);
        service.createForUser(bob.getUserId(), "B1", "m", "INFO", null);

        assertEquals(1, service.markAllRead(alice.getUserId()));
        assertEquals(0, service.countUnread(alice.getUserId()));
        assertEquals(1, service.countUnread(bob.getUserId()));
    }

    @Test
    void paginationClampsSize() {
        for (int i = 0; i < 3; i++) {
            service.createForUser(alice.getUserId(), "T" + i, "m", "INFO", null);
        }
        var page = service.listForUser(alice.getUserId(), -1, 9999);
        assertEquals(0, page.getPage());
        assertEquals(50, page.getSize());
        assertEquals(3, page.getTotalElements());
    }
}

package com.lumi.assistant.service.notification;

import com.lumi.assistant.common.ResourceNotFoundException;
import com.lumi.assistant.entity.Notification;
import com.lumi.assistant.entity.User;
import com.lumi.assistant.repository.NotificationRepository;
import com.lumi.assistant.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class NotificationServiceTest {

    private NotificationRepository notificationRepository;
    private UserRepository userRepository;
    private NotificationService service;

    @BeforeEach
    void setUp() {
        notificationRepository = mock(NotificationRepository.class);
        userRepository = mock(UserRepository.class);
        service = new NotificationService(notificationRepository, userRepository);
    }

    private static Notification notif(Long id, Long ownerId, boolean read) {
        User u = new User();
        u.setUserId(ownerId);
        Notification n = new Notification();
        n.setNotificationId(id);
        n.setUser(u);
        n.setTitle("T");
        n.setMessage("M");
        n.setRead(read);
        return n;
    }

    @Test
    void listClampsPageSize() {
        when(notificationRepository.findByUserUserIdOrderByCreatedAtDesc(eq(7L), any()))
                .thenReturn(new PageImpl<>(List.of(notif(1L, 7L, false)), PageRequest.of(0, 50), 1));
        var r = service.listForUser(7L, -1, 999);
        assertEquals(0, r.getPage());
        assertEquals(50, r.getSize());
        assertEquals(1, r.getContent().size());
    }

    @Test
    void markReadRejectsOtherUsersNotification() {
        when(notificationRepository.findById(1L)).thenReturn(Optional.of(notif(1L, 8L, false)));
        assertThrows(ResourceNotFoundException.class, () -> service.markRead(7L, 1L));
        verify(notificationRepository, never()).save(any());
    }

    @Test
    void markReadSetsReadAndTimestamp() {
        Notification n = notif(1L, 7L, false);
        when(notificationRepository.findById(1L)).thenReturn(Optional.of(n));
        var out = service.markRead(7L, 1L);
        assertEquals(Boolean.TRUE, out.getRead());
        assertNotNull(out.getReadAt());
    }

    @Test
    void markReadIsIdempotent() {
        Notification n = notif(1L, 7L, true);
        when(notificationRepository.findById(1L)).thenReturn(Optional.of(n));
        var out = service.markRead(7L, 1L);
        assertEquals(Boolean.TRUE, out.getRead());
        assertNull(out.getReadAt());
    }

    @Test
    void markAllReadUpdatesEveryUnread() {
        Notification a = notif(1L, 7L, false);
        Notification b = notif(2L, 7L, false);
        when(notificationRepository.findByUserUserIdAndReadFalseOrderByCreatedAtDesc(7L))
                .thenReturn(List.of(a, b));
        assertEquals(2, service.markAllRead(7L));
        assertTrue(a.getRead() && b.getRead());
        assertNotNull(a.getReadAt());
    }

    @Test
    void deleteRejectsOtherUsersNotification() {
        when(notificationRepository.findById(1L)).thenReturn(Optional.of(notif(1L, 8L, false)));
        assertThrows(ResourceNotFoundException.class, () -> service.delete(7L, 1L));
        verify(notificationRepository, never()).delete(any());
    }

    @Test
    void deleteOwnNotification() {
        Notification n = notif(1L, 7L, false);
        when(notificationRepository.findById(1L)).thenReturn(Optional.of(n));
        service.delete(7L, 1L);
        verify(notificationRepository).delete(n);
    }

    @Test
    void countUnreadDelegates() {
        when(notificationRepository.countByUserUserIdAndReadFalse(7L)).thenReturn(3L);
        assertEquals(3L, service.countUnread(7L));
    }

    @Test
    void createForUserRequiresExistingUser() {
        when(userRepository.findById(5L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,
                () -> service.createForUser(5L, "T", "M", "INFO", null));
    }

    @Test
    void createForUserDefaultsTypeAndUnread() {
        User u = new User();
        u.setUserId(5L);
        when(userRepository.findById(5L)).thenReturn(Optional.of(u));
        when(notificationRepository.save(any())).thenAnswer(inv -> {
            Notification n = inv.getArgument(0);
            n.setNotificationId(11L);
            return n;
        });
        var out = service.createForUser(5L, "T", "M", null, "/tickets/1");
        assertEquals(11L, out.getNotificationId());
        assertEquals("INFO", out.getType());
        assertEquals(Boolean.FALSE, out.getRead());
    }
}

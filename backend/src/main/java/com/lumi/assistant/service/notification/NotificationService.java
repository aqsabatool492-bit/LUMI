package com.lumi.assistant.service.notification;

import com.lumi.assistant.common.ResourceNotFoundException;
import com.lumi.assistant.dto.common.PageResponse;
import com.lumi.assistant.dto.notification.NotificationResponse;
import com.lumi.assistant.entity.Notification;
import com.lumi.assistant.entity.User;
import com.lumi.assistant.repository.NotificationRepository;
import com.lumi.assistant.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * User notifications (U1). Every read/mutation is scoped to the authenticated
 * user id: a notification belonging to another user is reported as not found
 * (never as forbidden) so ids cannot be probed.
 */
@Service
public class NotificationService {

    private static final int MAX_PAGE_SIZE = 50;

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationService(NotificationRepository notificationRepository,
                               UserRepository userRepository) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> listForUser(Long userId, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Pageable pageable = PageRequest.of(safePage, safeSize);
        Page<Notification> result =
                notificationRepository.findByUserUserIdOrderByCreatedAtDesc(userId, pageable);
        return PageResponse.of(result, NotificationResponse::from);
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> listUnread(Long userId) {
        return notificationRepository.findByUserUserIdAndReadFalseOrderByCreatedAtDesc(userId)
                .stream().map(NotificationResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public long countUnread(Long userId) {
        return notificationRepository.countByUserUserIdAndReadFalse(userId);
    }

    @Transactional
    public NotificationResponse markRead(Long userId, Long notificationId) {
        Notification n = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification", notificationId));
        if (n.getUser() == null || !userId.equals(n.getUser().getUserId())) {
            throw new ResourceNotFoundException("Notification", notificationId);
        }
        if (!Boolean.TRUE.equals(n.getRead())) {
            n.setRead(Boolean.TRUE);
            n.setReadAt(LocalDateTime.now());
        }
        return NotificationResponse.from(n);
    }

    @Transactional
    public int markAllRead(Long userId) {
        List<Notification> unread =
                notificationRepository.findByUserUserIdAndReadFalseOrderByCreatedAtDesc(userId);
        LocalDateTime now = LocalDateTime.now();
        for (Notification n : unread) {
            n.setRead(Boolean.TRUE);
            n.setReadAt(now);
        }
        return unread.size();
    }

    @Transactional
    public void delete(Long userId, Long notificationId) {
        Notification n = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification", notificationId));
        if (n.getUser() == null || !userId.equals(n.getUser().getUserId())) {
            throw new ResourceNotFoundException("Notification", notificationId);
        }
        notificationRepository.delete(n);
    }

    /** Creates a notification for a user (used by other services, e.g. ticket updates). */
    @Transactional
    public NotificationResponse createForUser(Long userId, String title, String message,
                                              String type, String link) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        Notification n = new Notification();
        n.setUser(user);
        n.setTitle(title);
        n.setMessage(message);
        n.setType(type == null ? "INFO" : type);
        n.setLink(link);
        n.setRead(Boolean.FALSE);
        return NotificationResponse.from(notificationRepository.save(n));
    }
}

package com.vietmarket.service;

import com.vietmarket.entity.Notification;
import com.vietmarket.entity.User;
import com.vietmarket.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Nghiệp vụ thông báo trong ứng dụng. */
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;

    /** Tạo một thông báo mới cho người dùng. */
    @Transactional
    public void push(User user, String title, String content, String link) {
        if (user == null) {
            return;
        }
        notificationRepository.save(new Notification(user, title, content, link));
    }

    /** Tạo thông báo một lần theo khóa chống trùng (dedupeKey) cho cùng một sự kiện. */
    @Transactional
    public boolean pushOnce(User user, String title, String content, String link, String dedupeKey) {
        if (user == null) {
            return false;
        }
        String cleanKey = (dedupeKey == null || dedupeKey.isBlank()) ? null : dedupeKey.trim();
        if (cleanKey != null && notificationRepository.existsByUserIdAndDedupeKey(user.getId(), cleanKey)) {
            return false;
        }
        Notification notification = new Notification(user, title, content, link);
        notification.setDedupeKey(cleanKey);
        notificationRepository.save(notification);
        return true;
    }

    public List<Notification> latestOf(Long userId) {
        return notificationRepository.findTop20ByUserIdOrderByCreatedAtDesc(userId);
    }

    public List<Notification> latestHeaderOf(Long userId) {
        return notificationRepository.findTop8ByUserIdOrderByCreatedAtDescIdDesc(userId);
    }

    public long unreadCount(Long userId) {
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }

    @Transactional
    public String open(Long id, User user) {
        Notification notification = notificationRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new com.vietmarket.exception.NotFoundException("Không tìm thấy thông báo."));
        notification.setRead(true);
        String link = notification.getLink();
        if (link == null) return "/notifications";
        try {
            var target = java.net.URI.create(link);
            if (target.isAbsolute()) {
                return target.getHost() != null && ("https".equalsIgnoreCase(target.getScheme())
                        || "http".equalsIgnoreCase(target.getScheme())) ? link : "/notifications";
            }
            String path = target.getPath();
            if (path == null || !path.startsWith("/") || path.startsWith("//") || path.contains("\\")
                    || path.chars().anyMatch(Character::isISOControl)) return "/notifications";
        } catch (IllegalArgumentException ex) {
            return "/notifications";
        }
        if (!user.isAdmin() && !user.isCustomerService() && link.matches("/cs/tickets/[0-9]+")) {
            return "/support" + link.substring("/cs/tickets".length());
        }
        return link;
    }

    @Transactional
    public void markAllRead(Long userId) {
        notificationRepository.markAllRead(userId);
    }
}

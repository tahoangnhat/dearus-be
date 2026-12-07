package com.dearus.service;

import com.dearus.api.ApiDtos.NotificationFeed;
import com.dearus.api.ApiDtos.NotificationView;
import com.dearus.domain.AppNotification;
import com.dearus.domain.UserAccount;
import com.dearus.repository.AppNotificationRepository;
import com.dearus.repository.UserAccountRepository;
import com.dearus.security.AppPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class NotificationService {
    private final AppNotificationRepository notifications;
    private final UserAccountRepository users;

    @Transactional(readOnly = true)
    public NotificationFeed list(AppPrincipal principal) {
        return new NotificationFeed(notifications.findTop50ByRecipient_IdOrderByCreatedAtDesc(principal.id()).stream().map(this::view).toList(),
                notifications.countByRecipient_IdAndReadAtIsNull(principal.id()));
    }

    @Transactional
    public void markRead(UUID id, AppPrincipal principal) {
        AppNotification item = notifications.findByIdAndRecipient_Id(id, principal.id()).orElseThrow(() -> ApiException.notFound("Thông báo không tồn tại."));
        if (item.getReadAt() == null) item.setReadAt(Instant.now());
    }

    @Transactional
    public void markAllRead(AppPrincipal principal) {
        notifications.markAllRead(principal.id(), Instant.now());
    }

    @Transactional
    public void send(UserAccount recipient, String type, String title, String message, String targetUrl) {
        if (recipient == null || recipient.getDeletedAt() != null) return;
        notifications.save(new AppNotification(recipient, type, title, message, targetUrl));
    }

    @Transactional
    public void send(UUID recipientId, String type, String title, String message, String targetUrl) {
        users.findById(recipientId).ifPresent(user -> send(user, type, title, message, targetUrl));
    }

    private NotificationView view(AppNotification item) {
        return new NotificationView(item.getId(), item.getType(), item.getTitle(), item.getMessage(), item.getTargetUrl(), item.getCreatedAt(), item.getReadAt());
    }
}

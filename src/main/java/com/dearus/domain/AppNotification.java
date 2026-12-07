package com.dearus.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "app_notifications", indexes = @Index(name = "idx_notifications_user_date", columnList = "recipient_id, created_at"))
@Getter @Setter @NoArgsConstructor
public class AppNotification {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "recipient_id", nullable = false)
    private UserAccount recipient;
    @Column(name = "notification_type", nullable = false, length = 32)
    private String type;
    @Column(nullable = false, length = 100)
    private String title;
    @Column(nullable = false, length = 500)
    private String message;
    @Column(name = "target_url", length = 300)
    private String targetUrl;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
    @Column(name = "read_at")
    private Instant readAt;

    public AppNotification(UserAccount recipient, String type, String title, String message, String targetUrl) {
        this.recipient = recipient; this.type = type; this.title = title; this.message = message;
        this.targetUrl = targetUrl; this.createdAt = Instant.now();
    }
}

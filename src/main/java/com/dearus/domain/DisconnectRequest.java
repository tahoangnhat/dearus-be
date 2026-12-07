package com.dearus.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "disconnect_requests", indexes = @Index(name = "idx_disconnect_pending", columnList = "status, expires_at"))
@Getter @Setter @NoArgsConstructor
public class DisconnectRequest {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "couple_id", nullable = false)
    private Couple couple;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "requester_id", nullable = false)
    private UserAccount requester;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 16)
    private DisconnectStatus status = DisconnectStatus.PENDING;
    @Column(name = "requester_deleted_account", nullable = false)
    private boolean requesterDeletedAccount;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;
    @Column(name = "responded_at")
    private Instant respondedAt;
}

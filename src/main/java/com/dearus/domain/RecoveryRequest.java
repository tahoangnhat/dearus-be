package com.dearus.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "recovery_requests", indexes = @Index(name = "idx_recovery_status_expiry", columnList = "status, expires_at"))
@Getter @Setter @NoArgsConstructor
public class RecoveryRequest {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "archived_couple_id", nullable = false)
    private Couple archivedCouple;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "requested_by_id", nullable = false)
    private UserAccount requestedBy;
    @Column(name = "partner_a_restore")
    private Boolean partnerARestore;
    @Column(name = "partner_b_restore")
    private Boolean partnerBRestore;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 16)
    private RecoveryStatus status = RecoveryStatus.PENDING;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;
}

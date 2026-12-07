package com.dearus.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "couple_invites", indexes = @Index(name = "idx_invites_expiry", columnList = "status, expires_at"))
@Getter @Setter @NoArgsConstructor
public class CoupleInvite {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "inviter_id", nullable = false)
    private UserAccount inviter;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 16)
    private InviteStatus status = InviteStatus.ACTIVE;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;
    @Column(name = "accepted_by_id")
    private UUID acceptedById;

    public CoupleInvite(String tokenHash, UserAccount inviter, Instant expiresAt) {
        this.tokenHash = tokenHash;
        this.inviter = inviter;
        this.expiresAt = expiresAt;
        this.createdAt = Instant.now();
    }
}

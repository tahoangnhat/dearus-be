package com.dearus.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "admin_audits", indexes = @Index(name = "idx_admin_audit_subject", columnList = "subject_user_id, created_at"))
@Getter @Setter @NoArgsConstructor
public class AdminAudit {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "actor_id", nullable = false)
    private UserAccount actor;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "subject_user_id", nullable = false)
    private UserAccount subject;
    @Column(nullable = false, length = 24)
    private String action;
    @Column(nullable = false, length = 500)
    private String reason;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
}

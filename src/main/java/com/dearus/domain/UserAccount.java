package com.dearus.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "app_users", indexes = @Index(name = "idx_users_active_couple", columnList = "active_couple_id"))
@Getter @Setter @NoArgsConstructor
public class UserAccount {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(nullable = false, unique = true, length = 254)
    private String email;
    @Column(name = "display_name", nullable = false, length = 80)
    private String displayName;
    @Column(name = "avatar_url", length = 500)
    private String avatarUrl;
    @Column(name = "birth_date")
    private LocalDate birthDate;
    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;
    @Enumerated(EnumType.STRING) @Column(name = "user_role", nullable = false, length = 16)
    private Role role = Role.USER;
    @Column(nullable = false)
    private boolean locked;
    @Column(name = "deleted_at")
    private Instant deletedAt;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "active_couple_id")
    private Couple activeCouple;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public UserAccount(String email, String displayName, String passwordHash) {
        this.email = email.toLowerCase();
        this.displayName = displayName;
        this.passwordHash = passwordHash;
        this.role = Role.USER;
        this.createdAt = Instant.now();
    }
}

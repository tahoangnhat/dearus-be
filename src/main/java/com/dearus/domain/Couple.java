package com.dearus.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "couples", indexes = @Index(name = "idx_couples_public_token", columnList = "public_token_hash"))
@Getter @Setter @NoArgsConstructor
public class Couple {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "partner_a_id", nullable = false)
    private UserAccount partnerA;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "partner_b_id", nullable = false)
    private UserAccount partnerB;
    @Column(name = "display_name", nullable = false, length = 100)
    private String displayName;
    @Column(name = "relationship_start_date")
    private LocalDate relationshipStartDate;
    @Column(name = "public_enabled", nullable = false)
    private boolean publicEnabled;
    @Column(name = "public_token_hash", unique = true, length = 64)
    private String publicTokenHash;
    @Column(name = "map_location_label", length = 160)
    private String mapLocationLabel;
    @Column(name = "map_latitude")
    private Double mapLatitude;
    @Column(name = "map_longitude")
    private Double mapLongitude;
    @Column(name = "canvas_json", columnDefinition = "text")
    private String canvasJson;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
    @Column(name = "archived_at")
    private Instant archivedAt;
    @Column(name = "archive_until")
    private Instant archiveUntil;

    public Couple(UserAccount partnerA, UserAccount partnerB) {
        this.partnerA = partnerA;
        this.partnerB = partnerB;
        this.displayName = partnerA.getDisplayName() + " & " + partnerB.getDisplayName();
        this.createdAt = Instant.now();
    }
}

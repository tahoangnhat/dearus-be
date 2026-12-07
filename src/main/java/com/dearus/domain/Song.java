package com.dearus.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "songs", indexes = @Index(name = "idx_songs_couple", columnList = "couple_id, sort_order"))
@Getter @Setter @NoArgsConstructor
public class Song {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "couple_id", nullable = false)
    private Couple couple;
    @Column(nullable = false, length = 120)
    private String title;
    @Column(length = 120)
    private String artist;
    @Column(nullable = false, length = 500)
    private String url;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "added_by_id", nullable = false)
    private UserAccount addedBy;
    @Column(name = "sort_order", nullable = false)
    private int sortOrder;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
}

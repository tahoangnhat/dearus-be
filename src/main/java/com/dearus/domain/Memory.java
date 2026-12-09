package com.dearus.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "memories", indexes = {
        @Index(name = "idx_memories_couple_date", columnList = "couple_id, happened_on"),
        @Index(name = "idx_memories_trash", columnList = "deleted_at")})
@Getter @Setter @NoArgsConstructor
public class Memory {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "couple_id", nullable = false)
    private Couple couple;
    @Column(nullable = false, length = 120)
    private String title;
    @Column(name = "happened_on", nullable = false)
    private LocalDate happenedOn;
    @Column(columnDefinition = "text")
    private String body;
    @Column(length = 160)
    private String location;
    @Column(nullable = false, length = 24)
    private String category = "little";
    @ElementCollection
    @CollectionTable(name = "memory_tags", joinColumns = @JoinColumn(name = "memory_id", foreignKey = @ForeignKey(name = "fk_memory_tags_memory")))
    @Column(name = "tag", nullable = false, length = 32)
    private List<String> tags = new ArrayList<>();
    @ElementCollection
    @CollectionTable(name = "memory_photos", joinColumns = @JoinColumn(name = "memory_id", foreignKey = @ForeignKey(name = "fk_memory_photos_memory")))
    @Column(name = "photo_id", nullable = false)
    private List<UUID> photoIds = new ArrayList<>();
    @Column(name = "song_url", length = 500)
    private String songUrl;
    @Column(name = "layout_json", columnDefinition = "text")
    private String layoutJson;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "created_by_id", nullable = false)
    private UserAccount createdBy;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();
    @Column(name = "deleted_at")
    private Instant deletedAt;
}

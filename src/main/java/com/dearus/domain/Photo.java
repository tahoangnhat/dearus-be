package com.dearus.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "photos", indexes = @Index(name = "idx_photos_couple", columnList = "couple_id, created_at"))
@Getter @Setter @NoArgsConstructor
public class Photo {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "couple_id", nullable = false)
    private Couple couple;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "uploaded_by_id", nullable = false)
    private UserAccount uploadedBy;
    @Column(name = "original_name", nullable = false, length = 180)
    private String originalName;
    @Column(name = "storage_key", nullable = false, unique = true, length = 80)
    private String storageKey;
    @Column(name = "thumbnail_key", nullable = false, unique = true, length = 80)
    private String thumbnailKey;
    @Column(nullable = false)
    private int width;
    @Column(nullable = false)
    private int height;
    @Column(name = "byte_size", nullable = false)
    private long byteSize;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
}

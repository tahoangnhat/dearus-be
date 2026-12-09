package com.dearus.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "store_items", indexes = @Index(name = "idx_store_items_visible_order", columnList = "visible, display_order"))
@Getter @Setter @NoArgsConstructor
public class StoreItem {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(nullable = false, unique = true, length = 80)
    private String slug;
    @Column(nullable = false, length = 100)
    private String name;
    @Enumerated(EnumType.STRING) @Column(name = "item_type", nullable = false, length = 16)
    private StoreItemType type;
    @Column(name = "feature_key", length = 40)
    private String featureKey;
    @Column(columnDefinition = "text")
    private String description;
    @Column(name = "asset_url", length = 500)
    private String assetUrl;
    @Column(name = "background_color", nullable = false, length = 9)
    private String backgroundColor = "#f8f6f0";
    @Column(name = "accent_color", nullable = false, length = 9)
    private String accentColor = "#385a43";
    @Column(name = "font_family", nullable = false, length = 100)
    private String fontFamily = "Georgia, serif";
    @Column(name = "price_vnd", nullable = false)
    private long priceVnd;
    @Column(nullable = false)
    private boolean visible = true;
    @Column(name = "display_order", nullable = false)
    private int displayOrder;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();
}

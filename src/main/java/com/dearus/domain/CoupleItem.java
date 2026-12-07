package com.dearus.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "couple_items", uniqueConstraints = @UniqueConstraint(name = "uq_couple_store_item", columnNames = {"couple_id", "store_item_id"}))
@Getter @Setter @NoArgsConstructor
public class CoupleItem {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "couple_id", nullable = false)
    private Couple couple;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "store_item_id", nullable = false)
    private StoreItem storeItem;
    @Column(nullable = false)
    private boolean applied;
    @Column(name = "acquired_at", nullable = false, updatable = false)
    private Instant acquiredAt = Instant.now();

    public CoupleItem(Couple couple, StoreItem storeItem) {
        this.couple = couple;
        this.storeItem = storeItem;
        this.acquiredAt = Instant.now();
    }
}

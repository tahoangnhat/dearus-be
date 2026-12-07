package com.dearus.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "payment_orders", indexes = @Index(name = "idx_payment_orders_expiry", columnList = "status, expires_at"))
@Getter @Setter @NoArgsConstructor
public class PaymentOrder {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "couple_id", nullable = false)
    private Couple couple;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "store_item_id", nullable = false)
    private StoreItem storeItem;
    @Column(name = "order_code", nullable = false, unique = true)
    private long orderCode;
    @Column(name = "amount_vnd", nullable = false)
    private long amountVnd;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 16)
    private PaymentStatus status = PaymentStatus.PENDING;
    @Column(name = "payment_link_id", length = 64)
    private String paymentLinkId;
    @Column(name = "checkout_url", length = 500)
    private String checkoutUrl;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;
    @Column(name = "paid_at")
    private Instant paidAt;
}

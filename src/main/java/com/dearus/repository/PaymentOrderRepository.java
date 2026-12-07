package com.dearus.repository;

import com.dearus.domain.PaymentOrder;
import com.dearus.domain.PaymentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface PaymentOrderRepository extends JpaRepository<PaymentOrder, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from PaymentOrder p join fetch p.couple join fetch p.storeItem where p.orderCode = :orderCode")
    Optional<PaymentOrder> lockByOrderCode(@Param("orderCode") long orderCode);
    Optional<PaymentOrder> findByIdAndCouple_Id(UUID id, UUID coupleId);
    @Query(value = "select nextval('payos_order_code_seq')", nativeQuery = true)
    long nextOrderCode();
    java.util.List<PaymentOrder> findAllByStatusAndExpiresAtBefore(PaymentStatus status, Instant now);
}

package com.dearus.repository;

import com.dearus.domain.AppNotification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AppNotificationRepository extends JpaRepository<AppNotification, UUID> {
    List<AppNotification> findTop50ByRecipient_IdOrderByCreatedAtDesc(UUID recipientId);
    long countByRecipient_IdAndReadAtIsNull(UUID recipientId);
    Optional<AppNotification> findByIdAndRecipient_Id(UUID id, UUID recipientId);
    void deleteAllByCreatedAtBefore(java.time.Instant before);
    @Modifying
    @Query("update AppNotification n set n.readAt = :now where n.recipient.id = :recipientId and n.readAt is null")
    int markAllRead(@Param("recipientId") UUID recipientId, @Param("now") java.time.Instant now);
}

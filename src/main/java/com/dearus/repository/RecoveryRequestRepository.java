package com.dearus.repository;

import com.dearus.domain.RecoveryRequest;
import com.dearus.domain.RecoveryStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RecoveryRequestRepository extends JpaRepository<RecoveryRequest, UUID> {
    Optional<RecoveryRequest> findFirstByArchivedCouple_IdAndStatus(UUID coupleId, RecoveryStatus status);
    List<RecoveryRequest> findAllByStatusAndExpiresAtBefore(RecoveryStatus status, Instant now);
    @Query("select r from RecoveryRequest r join r.archivedCouple c where r.status = :status and (c.partnerA.id = :userId or c.partnerB.id = :userId) order by r.createdAt desc")
    List<RecoveryRequest> findPendingForUser(@Param("status") RecoveryStatus status, @Param("userId") UUID userId);
    List<RecoveryRequest> findAllByStatusAndArchivedCouple_PartnerA_IdOrStatusAndArchivedCouple_PartnerB_Id(RecoveryStatus statusA, UUID partnerA, RecoveryStatus statusB, UUID partnerB);
}

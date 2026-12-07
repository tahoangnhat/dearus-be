package com.dearus.repository;

import com.dearus.domain.DisconnectRequest;
import com.dearus.domain.DisconnectStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DisconnectRequestRepository extends JpaRepository<DisconnectRequest, UUID> {
    Optional<DisconnectRequest> findFirstByCouple_IdAndStatusOrderByCreatedAtDesc(UUID coupleId, DisconnectStatus status);
    List<DisconnectRequest> findAllByStatusAndExpiresAtBefore(DisconnectStatus status, Instant now);
}

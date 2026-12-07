package com.dearus.repository;

import com.dearus.domain.Memory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MemoryRepository extends JpaRepository<Memory, UUID> {
    List<Memory> findAllByCouple_IdAndDeletedAtIsNullOrderByHappenedOnDescCreatedAtDesc(UUID coupleId);
    Optional<Memory> findByIdAndCouple_IdAndDeletedAtIsNull(UUID id, UUID coupleId);
    List<Memory> findAllByDeletedAtBefore(Instant before);
}

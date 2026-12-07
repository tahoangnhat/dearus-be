package com.dearus.repository;

import com.dearus.domain.Couple;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CoupleRepository extends JpaRepository<Couple, UUID> {
    Optional<Couple> findByPublicTokenHashAndPublicEnabledTrueAndArchivedAtIsNull(String publicTokenHash);

    @Query("""
        select c from Couple c where c.archivedAt is not null and c.archiveUntil > :now
        and ((c.partnerA.id = :a and c.partnerB.id = :b) or (c.partnerA.id = :b and c.partnerB.id = :a))
        order by c.archivedAt desc
        """)
    List<Couple> findRecoverable(@Param("a") UUID a, @Param("b") UUID b, @Param("now") Instant now);

    List<Couple> findAllByArchivedAtIsNotNullAndArchiveUntilBefore(Instant now);
}

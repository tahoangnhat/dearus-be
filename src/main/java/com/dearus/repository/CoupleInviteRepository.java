package com.dearus.repository;

import com.dearus.domain.CoupleInvite;
import com.dearus.domain.InviteStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.time.Instant;

public interface CoupleInviteRepository extends JpaRepository<CoupleInvite, UUID> {
    Optional<CoupleInvite> findByTokenHash(String tokenHash);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from CoupleInvite i join fetch i.inviter where i.tokenHash = :tokenHash")
    Optional<CoupleInvite> lockByTokenHash(@Param("tokenHash") String tokenHash);
    List<CoupleInvite> findAllByInviter_IdAndStatus(UUID inviterId, InviteStatus status);
    List<CoupleInvite> findAllByStatusAndExpiresAtBefore(InviteStatus status, Instant now);
}

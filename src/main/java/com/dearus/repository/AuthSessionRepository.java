package com.dearus.repository;

import com.dearus.domain.AuthSession;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface AuthSessionRepository extends JpaRepository<AuthSession, String> {
    void deleteAllByUser_Id(UUID userId);
    void deleteAllByExpiresAtBefore(Instant now);
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"user", "user.activeCouple"})
    Optional<AuthSession> findByTokenHashAndExpiresAtAfter(String tokenHash, Instant now);
}

package com.dearus.repository;

import com.dearus.domain.UserAccount;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserAccountRepository extends JpaRepository<UserAccount, UUID> {
    @Override
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"activeCouple"})
    Optional<UserAccount> findById(UUID id);
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"activeCouple"})
    Optional<UserAccount> findByEmailIgnoreCase(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from UserAccount u where u.id in :ids order by u.id")
    List<UserAccount> lockByIds(@Param("ids") List<UUID> ids);
}

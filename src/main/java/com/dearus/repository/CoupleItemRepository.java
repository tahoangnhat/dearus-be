package com.dearus.repository;

import com.dearus.domain.CoupleItem;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CoupleItemRepository extends JpaRepository<CoupleItem, UUID> {
    @EntityGraph(attributePaths = "storeItem")
    List<CoupleItem> findAllByCouple_IdOrderByAcquiredAtDesc(UUID coupleId);
    @EntityGraph(attributePaths = {"couple", "storeItem"})
    Optional<CoupleItem> findByCouple_IdAndStoreItem_Id(UUID coupleId, UUID itemId);
    boolean existsByCouple_IdAndStoreItem_Id(UUID coupleId, UUID itemId);
}

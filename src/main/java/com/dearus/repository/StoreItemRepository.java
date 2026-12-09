package com.dearus.repository;

import com.dearus.domain.StoreItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface StoreItemRepository extends JpaRepository<StoreItem, UUID> {
    List<StoreItem> findAllByVisibleTrueOrderByDisplayOrderAscNameAsc();
    List<StoreItem> findAllByOrderByDisplayOrderAscNameAsc();
    boolean existsByFeatureKey(String featureKey);
    boolean existsByFeatureKeyAndIdNot(String featureKey, UUID id);
}

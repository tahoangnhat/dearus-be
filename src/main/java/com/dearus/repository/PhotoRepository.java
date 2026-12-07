package com.dearus.repository;

import com.dearus.domain.Photo;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PhotoRepository extends JpaRepository<Photo, UUID> {
    List<Photo> findAllByCouple_IdOrderByCreatedAtDesc(UUID coupleId);
    Optional<Photo> findByIdAndCouple_Id(UUID id, UUID coupleId);
    List<Photo> findAllByCouple_Id(UUID coupleId);
}

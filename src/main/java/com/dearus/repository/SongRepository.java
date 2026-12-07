package com.dearus.repository;

import com.dearus.domain.Song;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SongRepository extends JpaRepository<Song, UUID> {
    List<Song> findAllByCouple_IdOrderBySortOrderAscCreatedAtAsc(UUID coupleId);
    Optional<Song> findByIdAndCouple_Id(UUID id, UUID coupleId);
}

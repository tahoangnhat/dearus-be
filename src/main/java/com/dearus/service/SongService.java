package com.dearus.service;
import com.dearus.api.ApiDtos.SongRequest;
import com.dearus.api.ApiDtos.SongView;
import com.dearus.api.ApiMapper;
import com.dearus.domain.Couple;
import com.dearus.domain.Song;
import com.dearus.repository.SongRepository;
import com.dearus.security.AppPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;
@Service @RequiredArgsConstructor
public class SongService {
    private final SongRepository songs;
    private final CurrentAccountService current;
    @Transactional(readOnly = true)
    public List<SongView> list(Couple couple) { return songs.findAllByCouple_IdOrderBySortOrderAscCreatedAtAsc(couple.getId()).stream().map(ApiMapper::song).toList(); }
    @Transactional
    public SongView add(SongRequest request, AppPrincipal p) {
        MemoryService.validateMusicUrl(request.url());
        Couple couple = current.activeCouple(p);
        Song s = new Song(); s.setCouple(couple); s.setAddedBy(current.user(p));
        s.setTitle(request.title().trim()); s.setArtist(request.artist()); s.setUrl(request.url().trim());
        s.setSortOrder(songs.findAllByCouple_IdOrderBySortOrderAscCreatedAtAsc(couple.getId()).size());
        return ApiMapper.song(songs.save(s));
    }
    @Transactional
    public void delete(UUID id, AppPrincipal p) {
        Couple couple = current.activeCouple(p);
        Song song = songs.findByIdAndCouple_Id(id, couple.getId()).orElseThrow(() -> ApiException.notFound("Bài hát không tồn tại."));
        songs.delete(song);
    }
}

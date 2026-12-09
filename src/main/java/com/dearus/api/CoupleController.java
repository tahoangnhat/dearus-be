package com.dearus.api;
import com.dearus.api.ApiDtos.*;
import com.dearus.domain.Couple;
import com.dearus.security.AppPrincipal;
import com.dearus.service.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;
import java.util.Map;
import java.util.UUID;
@RestController @RequestMapping("/api/couple") @RequiredArgsConstructor
public class CoupleController {
    private final CoupleService couples;
    private final CurrentAccountService current;
    private final MemoryService memories;
    private final PhotoService photos;
    private final SongService songs;
    private final DisconnectService disconnects;

    @GetMapping("/workspace") public Workspace workspace(@AuthenticationPrincipal AppPrincipal p) { return couples.workspace(p); }
    @PutMapping("/canvas") public ResponseEntity<Void> saveCanvas(@Valid @RequestBody CanvasUpdateRequest body, @AuthenticationPrincipal AppPrincipal p) {
        couples.saveCanvas(body, p); return ResponseEntity.noContent().build();
    }
    @PutMapping public CoupleView update(@Valid @RequestBody CoupleUpdate body, @AuthenticationPrincipal AppPrincipal p) { return couples.update(body, p); }
    @PutMapping("/map-location") public MapLocationView saveMapLocation(@Valid @RequestBody MapLocationRequest body, @AuthenticationPrincipal AppPrincipal p) { return couples.saveMapLocation(body, p); }
    @DeleteMapping("/map-location") public ResponseEntity<Void> clearMapLocation(@AuthenticationPrincipal AppPrincipal p) { couples.clearMapLocation(p); return ResponseEntity.noContent().build(); }
    @PutMapping("/public") public PublicLink toggle(@RequestBody PublicToggle body, @AuthenticationPrincipal AppPrincipal p) { return couples.togglePublic(body.enabled(), p); }
    @PostMapping("/public/rotate") public PublicLink rotate(@AuthenticationPrincipal AppPrincipal p) { return couples.rotatePublicLink(p); }

    @GetMapping("/memories")
    public List<MemoryView> memories(@RequestParam(required = false) Integer year, @RequestParam(required = false) String tag,
                                     @AuthenticationPrincipal AppPrincipal p) { return couples.memories(p, year, tag); }
    @PostMapping("/memories") public MemoryView createMemory(@Valid @RequestBody MemoryRequest body, @AuthenticationPrincipal AppPrincipal p) { return memories.create(body, p); }
    @PutMapping("/memories/{id}") public MemoryView updateMemory(@PathVariable UUID id, @Valid @RequestBody MemoryRequest body, @AuthenticationPrincipal AppPrincipal p) { return memories.update(id, body, p); }
    @DeleteMapping("/memories/{id}") public ResponseEntity<Void> deleteMemory(@PathVariable UUID id, @AuthenticationPrincipal AppPrincipal p) { memories.delete(id, p); return ResponseEntity.noContent().build(); }

    @GetMapping("/photos") public List<PhotoView> photoList(@AuthenticationPrincipal AppPrincipal p) { return couples.photos(p); }
    @PostMapping(value = "/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public List<PhotoView> uploadPhotos(@RequestPart("files") List<MultipartFile> files, @AuthenticationPrincipal AppPrincipal p) {
        Couple couple = current.activeCouple(p);
        return photos.upload(files, couple, current.user(p));
    }
    @GetMapping("/photos/{id}/content")
    public ResponseEntity<Resource> photoContent(@PathVariable UUID id, @RequestParam(defaultValue = "false") boolean thumbnail, @AuthenticationPrincipal AppPrincipal p) {
        Couple couple = current.activeCouple(p);
        Resource resource = photos.content(id, couple.getId(), thumbnail);
        return ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG).cacheControl(CacheControl.noStore()).body(resource);
    }
    @DeleteMapping("/photos/{id}") public ResponseEntity<Void> deletePhoto(@PathVariable UUID id, @AuthenticationPrincipal AppPrincipal p) { photos.delete(id, current.activeCouple(p)); return ResponseEntity.noContent().build(); }

    @GetMapping("/songs") public List<SongView> songList(@AuthenticationPrincipal AppPrincipal p) { return songs.list(current.activeCouple(p)); }
    @PostMapping("/songs") public SongView addSong(@Valid @RequestBody SongRequest body, @AuthenticationPrincipal AppPrincipal p) { return songs.add(body, p); }
    @DeleteMapping("/songs/{id}") public ResponseEntity<Void> deleteSong(@PathVariable UUID id, @AuthenticationPrincipal AppPrincipal p) { songs.delete(id, p); return ResponseEntity.noContent().build(); }

    @PostMapping("/disconnect-requests") public DisconnectView requestDisconnect(@AuthenticationPrincipal AppPrincipal p) { return disconnects.request(p); }
    @PostMapping("/disconnect-requests/{id}/decision")
    public DisconnectView decideDisconnect(@PathVariable UUID id, @RequestBody DisconnectDecision body, @AuthenticationPrincipal AppPrincipal p) {
        return disconnects.decide(id, body.accept(), p);
    }
}

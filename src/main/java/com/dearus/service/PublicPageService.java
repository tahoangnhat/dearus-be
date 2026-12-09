package com.dearus.service;
import com.dearus.api.ApiDtos.*;
import com.dearus.api.ApiMapper;
import com.dearus.domain.Couple;
import com.dearus.domain.CoupleItem;
import com.dearus.repository.*;
import com.dearus.security.TokenHashes;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;
@Service @RequiredArgsConstructor
public class PublicPageService {
    private final CoupleRepository couples;
    private final MemoryService memories;
    private final SongRepository songs;
    private final PhotoRepository photos;
    private final PhotoService photoService;
    private final CoupleItemRepository coupleItems;
    @Transactional(readOnly = true)
    public PublicWorkspace workspace(String token) {
        Couple c = find(token);
        List<CoupleItem> ownedItems = coupleItems.findAllByCouple_IdOrderByAcquiredAtDesc(c.getId());
        List<CoupleItem> appliedItems = ownedItems.stream().filter(CoupleItem::isApplied).toList();
        List<CoupleItem> publicItems = ownedItems.stream()
                .filter(item -> item.isApplied() || "PHOTO_FRAME".equals(item.getStoreItem().getFeatureKey())).toList();
        List<PhotoView> visiblePhotos = photos.findAllByCouple_IdOrderByCreatedAtDesc(c.getId()).stream()
                .map(p -> new PhotoView(p.getId(), p.getOriginalName(), p.getWidth(), p.getHeight(), p.getByteSize(),
                        "/api/public/" + token + "/photos/" + p.getId() + "/content",
                        "/api/public/" + token + "/photos/" + p.getId() + "/content?thumbnail=true", p.getCreatedAt())).toList();
        return new PublicWorkspace(ApiMapper.couple(c), memories.list(c, null, null), visiblePhotos,
                songs.findAllByCouple_IdOrderBySortOrderAscCreatedAtAsc(c.getId()).stream().map(ApiMapper::song).toList(),
                publicItems.stream().map(i -> ApiMapper.storeItem(i.getStoreItem(), i)).toList(),
                appliedItems.stream().anyMatch(i -> "MEMORY_MAP".equals(i.getStoreItem().getFeatureKey()))
                        && c.getMapLocationLabel() != null && c.getMapLatitude() != null && c.getMapLongitude() != null
                        ? new MapLocationView(c.getMapLocationLabel(), c.getMapLatitude(), c.getMapLongitude()) : null,
                c.getCanvasJson());
    }
    @Transactional(readOnly = true)
    public Resource photo(String token, UUID id, boolean thumbnail) { Couple c = find(token); return photoService.content(id, c.getId(), thumbnail); }
    private Couple find(String token) {
        return couples.findByPublicTokenHashAndPublicEnabledTrueAndArchivedAtIsNull(TokenHashes.sha256(token))
                .orElseThrow(() -> ApiException.notFound("Liên kết không còn khả dụng."));
    }
}

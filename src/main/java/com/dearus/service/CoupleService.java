package com.dearus.service;
import com.dearus.api.ApiDtos.*;
import com.dearus.api.ApiMapper;
import com.dearus.domain.*;
import com.dearus.repository.*;
import com.dearus.security.AppPrincipal;
import com.dearus.security.TokenHashes;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.List;
@Service @RequiredArgsConstructor
public class CoupleService {
    private final CurrentAccountService current;
    private final MemoryService memories;
    private final PhotoService photos;
    private final SongRepository songs;
    private final DisconnectRequestRepository disconnects;
    private final CoupleItemRepository coupleItems;
    private final NotificationService notifications;
    @Value("${app.frontend-url:http://localhost:5173}") private String frontendUrl;
    @Transactional(readOnly = true)
    public Workspace workspace(AppPrincipal p) {
        Couple c = current.activeCouple(p); UserAccount me = current.user(p);
        UserAccount partner = c.getPartnerA().getId().equals(me.getId()) ? c.getPartnerB() : c.getPartnerA();
        DisconnectRequest req = disconnects.findFirstByCouple_IdAndStatusOrderByCreatedAtDesc(c.getId(), DisconnectStatus.PENDING)
                .filter(r -> r.getExpiresAt().isAfter(java.time.Instant.now())).orElse(null);
        return new Workspace(ApiMapper.couple(c), ApiMapper.user(me), ApiMapper.user(partner),
                memories.list(c, null, null), photos.list(c),
                songs.findAllByCouple_IdOrderBySortOrderAscCreatedAtAsc(c.getId()).stream().map(ApiMapper::song).toList(),
                coupleItems.findAllByCouple_IdOrderByAcquiredAtDesc(c.getId()).stream().map(i -> ApiMapper.storeItem(i.getStoreItem(), i)).toList(),
                ApiMapper.disconnect(req), mapLocation(c), c.getCanvasJson());
    }

    @Transactional
    public void saveCanvas(CanvasUpdateRequest request, AppPrincipal p) {
        Couple couple = current.activeCouple(p);
        couple.setCanvasJson(request.canvasJson());
    }

    @Transactional
    public MapLocationView saveMapLocation(MapLocationRequest request, AppPrincipal p) {
        Couple c = current.activeCouple(p);
        boolean hasAppliedMap = coupleItems.findAllByCouple_IdOrderByAcquiredAtDesc(c.getId()).stream()
                .anyMatch(owned -> owned.isApplied() && "MEMORY_MAP".equals(owned.getStoreItem().getFeatureKey()));
        if (!hasAppliedMap) throw ApiException.forbidden("Hãy sở hữu và bật sticker Bản đồ kỉ niệm trước khi ghim địa điểm.");
        c.setMapLocationLabel(request.label().trim());
        c.setMapLatitude(request.latitude());
        c.setMapLongitude(request.longitude());
        return mapLocation(c);
    }

    @Transactional
    public void clearMapLocation(AppPrincipal p) {
        Couple c = current.activeCouple(p);
        c.setMapLocationLabel(null);
        c.setMapLatitude(null);
        c.setMapLongitude(null);
    }

    private MapLocationView mapLocation(Couple c) {
        if (c.getMapLocationLabel() == null || c.getMapLatitude() == null || c.getMapLongitude() == null) return null;
        return new MapLocationView(c.getMapLocationLabel(), c.getMapLatitude(), c.getMapLongitude());
    }
    @Transactional
    public CoupleView update(CoupleUpdate update, AppPrincipal p) {
        Couple c = current.activeCouple(p);
        UserAccount me = current.user(p);
        UserAccount partner = c.getPartnerA().getId().equals(me.getId()) ? c.getPartnerB() : c.getPartnerA();
        if (update.relationshipStartDate() != null && update.relationshipStartDate().isAfter(LocalDate.now()))
            throw ApiException.badRequest("future_start_date", "Ngày bắt đầu không thể ở tương lai.");
        boolean changed = !c.getDisplayName().equals(update.displayName().trim()) || !java.util.Objects.equals(c.getRelationshipStartDate(), update.relationshipStartDate());
        c.setDisplayName(update.displayName().trim()); c.setRelationshipStartDate(update.relationshipStartDate());
        if (changed) notifications.send(partner, "SPACE_UPDATED", "Không gian vừa được cập nhật", me.getDisplayName() + " đã thay đổi thông tin chung của hai bạn.", "/");
        return ApiMapper.couple(c);
    }
    @Transactional
    public PublicLink togglePublic(boolean enabled, AppPrincipal p) {
        Couple c = current.activeCouple(p);
        UserAccount me = current.user(p);
        UserAccount partner = c.getPartnerA().getId().equals(me.getId()) ? c.getPartnerB() : c.getPartnerA();
        if (!enabled) {
            boolean wasEnabled = c.isPublicEnabled(); c.setPublicEnabled(false); c.setPublicTokenHash(null);
            if (wasEnabled) notifications.send(partner, "PUBLIC_DISABLED", "Trang công khai đã tắt", me.getDisplayName() + " đã tắt liên kết chia sẻ. Liên kết cũ không còn hoạt động.", "/");
            return new PublicLink(false, null, null);
        }
        if (c.isPublicEnabled()) return new PublicLink(true, null, null);
        String token = TokenHashes.randomToken(); c.setPublicEnabled(true); c.setPublicTokenHash(TokenHashes.sha256(token));
        notifications.send(partner, "PUBLIC_ENABLED", "Trang công khai đã bật", me.getDisplayName() + " đã bật chia sẻ. Người có liên kết sẽ xem được nội dung không gian.", "/");
        return link(token);
    }
    @Transactional
    public PublicLink rotatePublicLink(AppPrincipal p) {
        Couple c = current.activeCouple(p);
        if (!c.isPublicEnabled()) throw ApiException.conflict("public_page_disabled", "Hãy bật trang công khai trước.");
        String token = TokenHashes.randomToken(); c.setPublicTokenHash(TokenHashes.sha256(token));
        UserAccount me = current.user(p);
        UserAccount partner = c.getPartnerA().getId().equals(me.getId()) ? c.getPartnerB() : c.getPartnerA();
        notifications.send(partner, "PUBLIC_LINK_ROTATED", "Liên kết công khai đã đổi", me.getDisplayName() + " đã thay liên kết. Liên kết cũ không còn hoạt động.", "/");
        return link(token);
    }
    private PublicLink link(String token) { return new PublicLink(true, token, frontendUrl.replaceAll("/$", "") + "/v/" + token); }
    public List<MemoryView> memories(AppPrincipal p, Integer year, String tag) { return memories.list(current.activeCouple(p), year, tag); }
    public List<PhotoView> photos(AppPrincipal p) { return photos.list(current.activeCouple(p)); }
}

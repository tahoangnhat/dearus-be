package com.dearus.api;
import com.dearus.api.ApiDtos.*;
import com.dearus.domain.*;
public final class ApiMapper {
    private ApiMapper() { }
    public static UserView user(UserAccount user) {
        return new UserView(user.getId(), user.getEmail(), user.getDisplayName(), user.getAvatarUrl(), user.getBirthDate(), user.getRole().name(),
                user.getActiveCouple() != null, user.getActiveCouple() == null ? null : user.getActiveCouple().getId());
    }
    public static PartnerView partner(UserAccount user) { return new PartnerView(user.getId(), user.getDisplayName()); }
    public static CoupleView couple(Couple c) {
        return new CoupleView(c.getId(), c.getDisplayName(), c.getRelationshipStartDate(), c.isPublicEnabled(), partner(c.getPartnerA()), partner(c.getPartnerB()));
    }
    public static MemoryView memory(Memory m) {
        return new MemoryView(m.getId(), m.getTitle(), m.getHappenedOn(), m.getBody(), m.getLocation(), m.getCategory(),
                new java.util.ArrayList<>(m.getTags()), new java.util.ArrayList<>(m.getPhotoIds()), m.getSongUrl(),
                m.getLayoutJson(), m.getCreatedBy().getDisplayName(), m.getCreatedAt(), m.getUpdatedAt());
    }
    public static PhotoView photo(Photo p) {
        return new PhotoView(p.getId(), p.getOriginalName(), p.getWidth(), p.getHeight(), p.getByteSize(),
                "/api/couple/photos/" + p.getId() + "/content", "/api/couple/photos/" + p.getId() + "/content?thumbnail=true", p.getCreatedAt());
    }
    public static SongView song(Song s) { return new SongView(s.getId(), s.getTitle(), s.getArtist(), s.getUrl(), s.getSortOrder(), s.getCreatedAt()); }
    public static DisconnectView disconnect(DisconnectRequest r) {
        return r == null ? null : new DisconnectView(r.getId(), r.getRequester().getId(), r.getRequester().getDisplayName(),
                r.getStatus().name(), r.getCreatedAt(), r.getExpiresAt(), r.isRequesterDeletedAccount());
    }
    public static RecoveryView recovery(RecoveryRequest r, UserAccount current) {
        Couple c = r.getArchivedCouple();
        boolean a = c.getPartnerA().getId().equals(current.getId());
        return new RecoveryView(r.getId(), c.getDisplayName(), r.getExpiresAt(),
                a ? r.getPartnerARestore() : r.getPartnerBRestore(), a ? r.getPartnerBRestore() : r.getPartnerARestore());
    }
    public static StoreItemView storeItem(StoreItem item, CoupleItem owned) {
        return new StoreItemView(item.getId(), item.getSlug(), item.getName(), item.getType().name(), item.getFeatureKey(),
                item.getDescription(), item.getAssetUrl(), item.getBackgroundColor(), item.getAccentColor(), item.getFontFamily(), item.getPriceVnd(),
                item.isVisible(), item.getDisplayOrder(), owned != null, owned != null && owned.isApplied(),
                owned == null ? null : owned.getAcquiredAt());
    }
    public static PaymentOrderView paymentOrder(PaymentOrder order) {
        return new PaymentOrderView(order.getId(), order.getAmountVnd(), order.getStatus().name(), order.getCheckoutUrl(), order.getExpiresAt());
    }
}

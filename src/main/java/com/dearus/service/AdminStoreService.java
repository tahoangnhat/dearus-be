package com.dearus.service;

import com.dearus.api.ApiDtos.StoreItemRequest;
import com.dearus.api.ApiDtos.StoreItemView;
import com.dearus.api.ApiMapper;
import com.dearus.domain.StoreItem;
import com.dearus.domain.StoreItemType;
import com.dearus.repository.StoreItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AdminStoreService {
    private final StoreItemRepository items;

    @Transactional(readOnly = true)
    public List<StoreItemView> list() {
        return items.findAllByOrderByDisplayOrderAscNameAsc().stream().map(item -> ApiMapper.storeItem(item, null)).toList();
    }

    @Transactional
    public StoreItemView create(StoreItemRequest request) {
        validateAssetUrl(request.assetUrl());
        StoreItem item = new StoreItem();
        apply(item, request);
        return ApiMapper.storeItem(items.save(item), null);
    }

    @Transactional
    public StoreItemView update(UUID id, StoreItemRequest request) {
        validateAssetUrl(request.assetUrl());
        StoreItem item = items.findById(id).orElseThrow(() -> ApiException.notFound("Vật phẩm không tồn tại."));
        apply(item, request);
        return ApiMapper.storeItem(item, null);
    }

    private void apply(StoreItem item, StoreItemRequest request) {
        if ("MEMORY_MAP".equals(request.featureKey()) && request.type() != StoreItemType.STICKER)
            throw ApiException.badRequest("invalid_feature_item", "Bản đồ kỉ niệm phải là một sticker.");
        if ("PHOTO_FRAME".equals(request.featureKey()) && request.type() != StoreItemType.STICKER)
            throw ApiException.badRequest("invalid_feature_item", "Khung ảnh phải được tạo dưới dạng vật phẩm trang trí.");
        if ("MEMORY_MAP".equals(request.featureKey()) && request.priceVnd() <= 0)
            throw ApiException.badRequest("paid_feature_required", "Sticker bản đồ cần có giá lớn hơn 0.");
        if ("MEMORY_MAP".equals(request.featureKey()) && (item.getId() == null
                ? items.existsByFeatureKey("MEMORY_MAP")
                : items.existsByFeatureKeyAndIdNot("MEMORY_MAP", item.getId())))
            throw ApiException.conflict("duplicate_feature_item", "Cửa hàng chỉ có thể có một sticker Bản đồ kỉ niệm.");
        item.setSlug(request.slug().trim()); item.setName(request.name().trim()); item.setType(request.type());
        item.setFeatureKey(request.featureKey() == null || request.featureKey().isBlank() ? null : request.featureKey());
        item.setDescription(request.description()); item.setAssetUrl(request.assetUrl() == null || request.assetUrl().isBlank() ? null : request.assetUrl().trim());
        item.setBackgroundColor(request.backgroundColor()); item.setAccentColor(request.accentColor());
        item.setFontFamily(request.fontFamily().trim()); item.setPriceVnd(request.priceVnd());
        item.setVisible(request.visible()); item.setDisplayOrder(request.displayOrder()); item.setUpdatedAt(Instant.now());
    }

    private void validateAssetUrl(String value) {
        if (value == null || value.isBlank()) return;
        try {
            URI uri = URI.create(value.trim());
            boolean safeRemote = "https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null;
            boolean localAsset = uri.getScheme() == null && value.startsWith("/assets/") && !value.contains("..");
            if (!safeRemote && !localAsset) throw ApiException.badRequest("invalid_asset_url", "Ảnh vật phẩm phải dùng HTTPS hoặc đường dẫn /assets/.");
        } catch (IllegalArgumentException exception) {
            throw ApiException.badRequest("invalid_asset_url", "Đường dẫn ảnh vật phẩm không hợp lệ.");
        }
    }
}

package com.dearus.config;

import com.dearus.domain.StoreItem;
import com.dearus.domain.StoreItemType;
import com.dearus.repository.StoreItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Instant;

@Configuration
@RequiredArgsConstructor
public class StoreCatalogSeeder {
    private final StoreItemRepository items;

    @Bean
    ApplicationRunner seedStarterItems() {
        return args -> {
            if (items.count() != 0) return;
            items.save(sticker("hoa-nho", "Hoa nhỏ xinh", "Một bông hoa dịu dàng cho trang kỉ niệm.", "#f8f6f0", "#638265", 10));
            items.save(sticker("trang-sao", "Trăng và sao", "Một chút ánh trăng cho góc riêng của hai bạn.", "#f3f0eb", "#786e89", 20));
            StoreItem theme = sticker("la-non", "Tông lá non", "Bảng màu xanh lá dịu cho không gian chung.", "#f8f6f0", "#385a43", 30);
            theme.setType(StoreItemType.THEME); theme.setFontFamily("Georgia, serif"); items.save(theme);
        };
    }

    private StoreItem sticker(String slug, String name, String description, String background, String accent, int order) {
        StoreItem item = new StoreItem(); item.setSlug(slug); item.setName(name); item.setDescription(description);
        item.setType(StoreItemType.STICKER); item.setPriceVnd(0); item.setVisible(true); item.setDisplayOrder(order);
        item.setBackgroundColor(background); item.setAccentColor(accent); item.setFontFamily("Georgia, serif");
        item.setCreatedAt(Instant.now()); item.setUpdatedAt(Instant.now()); return item;
    }
}

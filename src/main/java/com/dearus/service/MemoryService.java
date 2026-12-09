package com.dearus.service;
import com.dearus.api.ApiDtos.MemoryRequest;
import com.dearus.api.ApiDtos.MemoryView;
import com.dearus.api.ApiMapper;
import com.dearus.domain.*;
import com.dearus.repository.MemoryRepository;
import com.dearus.repository.PhotoRepository;
import com.dearus.security.AppPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.*;
@Service @RequiredArgsConstructor
public class MemoryService {
    private static final Set<String> CATEGORIES = Set.of("travel", "date", "little", "other");
    private final MemoryRepository memories;
    private final PhotoRepository photos;
    private final CurrentAccountService current;
    private final NotificationService notifications;

    @Transactional(readOnly = true)
    public List<MemoryView> list(Couple couple, Integer year, String tag) {
        return memories.findAllByCouple_IdAndDeletedAtIsNullOrderByHappenedOnDescCreatedAtDesc(couple.getId()).stream()
                .filter(m -> year == null || m.getHappenedOn().getYear() == year)
                .filter(m -> tag == null || m.getTags().stream().anyMatch(t -> t.equalsIgnoreCase(tag)))
                .map(ApiMapper::memory).toList();
    }
    @Transactional
    public MemoryView create(MemoryRequest request, AppPrincipal principal) {
        Couple couple = current.activeCouple(principal); validate(request, couple);
        Memory memory = new Memory();
        UserAccount author = current.user(principal);
        memory.setCouple(couple); memory.setCreatedBy(author); apply(memory, request);
        UserAccount partner = couple.getPartnerA().getId().equals(author.getId()) ? couple.getPartnerB() : couple.getPartnerA();
        notifications.send(partner, "MEMORY_CREATED", "Có kỉ niệm mới", author.getDisplayName() + " vừa lưu “" + request.title().trim() + "”.", "/");
        return ApiMapper.memory(memories.save(memory));
    }
    @Transactional
    public MemoryView update(UUID id, MemoryRequest request, AppPrincipal principal) {
        Couple couple = current.activeCouple(principal); validate(request, couple);
        Memory memory = memories.findByIdAndCouple_IdAndDeletedAtIsNull(id, couple.getId()).orElseThrow(() -> ApiException.notFound("Kỉ niệm không tồn tại."));
        apply(memory, request); memory.setUpdatedAt(Instant.now());
        return ApiMapper.memory(memory);
    }
    @Transactional
    public void delete(UUID id, AppPrincipal principal) {
        Couple couple = current.activeCouple(principal);
        Memory memory = memories.findByIdAndCouple_IdAndDeletedAtIsNull(id, couple.getId()).orElseThrow(() -> ApiException.notFound("Kỉ niệm không tồn tại."));
        memory.setDeletedAt(Instant.now());
    }
    private void apply(Memory memory, MemoryRequest request) {
        memory.setTitle(request.title().trim()); memory.setHappenedOn(request.happenedOn());
        memory.setBody(request.body()); memory.setLocation(request.location()); memory.setCategory(request.category());
        memory.setSongUrl(request.songUrl()); memory.setLayoutJson(request.layoutJson());
        memory.setTags(request.tags() == null ? new ArrayList<>() : request.tags().stream().filter(Objects::nonNull)
                .map(String::trim).filter(s -> !s.isBlank()).distinct().limit(10).toList());
        memory.setPhotoIds(request.photoIds() == null ? new ArrayList<>() : request.photoIds().stream().distinct().limit(50).toList());
    }
    private void validate(MemoryRequest request, Couple couple) {
        if (!CATEGORIES.contains(request.category())) throw ApiException.badRequest("invalid_category", "Thẻ kỉ niệm không hợp lệ.");
        if (request.photoIds() != null && !request.photoIds().isEmpty()) {
            List<Photo> matches = photos.findAllById(request.photoIds());
            if (matches.size() != request.photoIds().stream().distinct().count() || matches.stream().anyMatch(p -> !p.getCouple().getId().equals(couple.getId())))
                throw ApiException.forbidden("Ảnh đính kèm không thuộc không gian của bạn.");
        }
        if (request.songUrl() != null && !request.songUrl().isBlank()) validateMusicUrl(request.songUrl());
    }
    public static void validateMusicUrl(String value) {
        try {
            java.net.URI uri = java.net.URI.create(value.trim());
            String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
            boolean allowed = host.equals("youtube.com") || host.endsWith(".youtube.com") || host.equals("youtu.be") ||
                    host.equals("open.spotify.com") || host.equals("spotify.link");
            if (!"https".equalsIgnoreCase(uri.getScheme()) || !allowed)
                throw ApiException.badRequest("invalid_music_url", "Chỉ hỗ trợ liên kết YouTube hoặc Spotify.");
        } catch (IllegalArgumentException exception) {
            throw ApiException.badRequest("invalid_music_url", "Liên kết nhạc không hợp lệ.");
        }
    }
}

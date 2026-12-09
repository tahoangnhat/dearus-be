package com.dearus.api;
import jakarta.validation.constraints.*;
import com.dearus.domain.StoreItemType;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
public final class ApiDtos {
    private ApiDtos() { }
    public record RegisterRequest(@NotBlank @Email @Size(max = 254) String email, @NotBlank @Size(min = 8, max = 72) String password, @NotBlank @Size(min = 2, max = 80) String displayName) { }
    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) { }
    public record UserView(UUID id, String email, String displayName, String avatarUrl, LocalDate birthDate, String role, boolean paired, UUID coupleId) { }
    public record AuthResponse(UserView user) { }
    public record CsrfResponse(String token) { }
    public record InviteCreated(String token, String url, Instant expiresAt) { }
    public record InvitePreview(String inviterName, Instant expiresAt, boolean valid, String message) { }
    public record InviteAcceptResult(boolean recoveryRequired, UUID recoveryRequestId, CoupleView couple) { }
    public record PartnerView(UUID id, String displayName) { }
    public record CoupleView(UUID id, String displayName, LocalDate relationshipStartDate, boolean publicEnabled, PartnerView partnerA, PartnerView partnerB) { }
    public record MapLocationView(String label, double latitude, double longitude) { }
    public record MapLocationRequest(@NotBlank @Size(max = 160) String label,
                                     @NotNull @DecimalMin("-85.0") @DecimalMax("85.0") Double latitude,
                                     @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude) { }
    public record Workspace(CoupleView couple, UserView me, UserView partner, List<MemoryView> memories, List<PhotoView> photos, List<SongView> songs, List<StoreItemView> items, DisconnectView disconnectRequest, MapLocationView mapLocation, String canvasJson) { }
    public record PublicWorkspace(CoupleView couple, List<MemoryView> memories, List<PhotoView> photos, List<SongView> songs, List<StoreItemView> items, MapLocationView mapLocation, String canvasJson) { }
    public record CanvasUpdateRequest(@NotBlank @Size(max = 1000000) String canvasJson) { }
    public record CoupleUpdate(@NotBlank @Size(max = 100) String displayName, LocalDate relationshipStartDate) { }
    public record PublicToggle(boolean enabled) { }
    public record PublicLink(boolean enabled, String token, String url) { }
    public record MemoryRequest(@NotBlank @Size(max = 120) String title, @NotNull LocalDate happenedOn, @Size(max = 4000) String body, @Size(max = 160) String location, @NotBlank @Size(max = 24) String category, List<@Size(max = 32) String> tags, List<UUID> photoIds, @Size(max = 500) String songUrl, @Size(max = 12000) String layoutJson) { }
    public record MemoryView(UUID id, String title, LocalDate happenedOn, String body, String location, String category, List<String> tags, List<UUID> photoIds, String songUrl, String layoutJson, String createdByName, Instant createdAt, Instant updatedAt) { }
    public record PhotoView(UUID id, String originalName, int width, int height, long byteSize, String contentUrl, String thumbnailUrl, Instant createdAt) { }
    public record SongRequest(@NotBlank @Size(max = 120) String title, @Size(max = 120) String artist, @NotBlank @Size(max = 500) String url) { }
    public record SongView(UUID id, String title, String artist, String url, int sortOrder, Instant createdAt) { }
    public record DisconnectCreate(boolean deleteAccount) { }
    public record DisconnectDecision(boolean accept) { }
    public record DisconnectView(UUID id, UUID requesterId, String requesterName, String status, Instant createdAt, Instant expiresAt, boolean requesterDeletedAccount) { }
    public record RecoveryDecision(boolean restore) { }
    public record RecoveryView(UUID id, String coupleName, Instant expiresAt, Boolean myChoice, Boolean partnerChoice) { }
    public record AdminUserView(UUID id, String email, String displayName, String role, boolean locked, UUID coupleId, Instant createdAt) { }
    public record LockRequest(@NotBlank @Size(max = 500) String reason) { }
    public record StoreItemView(UUID id, String slug, String name, String type, String featureKey, String description, String assetUrl,
                                String backgroundColor, String accentColor, String fontFamily, long priceVnd,
                                boolean visible, int displayOrder, boolean owned, boolean applied, Instant acquiredAt) { }
    public record StoreItemRequest(@NotBlank @Pattern(regexp = "[a-z0-9]+(?:-[a-z0-9]+)*") @Size(max = 80) String slug,
                                   @NotBlank @Size(max = 100) String name, @NotNull StoreItemType type,
                                   @Pattern(regexp = "^(|MEMORY_MAP|PHOTO_FRAME)$") String featureKey,
                                   @Size(max = 2000) String description, @Size(max = 500) String assetUrl,
                                   @NotBlank @Pattern(regexp = "#[0-9A-Fa-f]{6}") String backgroundColor,
                                   @NotBlank @Pattern(regexp = "#[0-9A-Fa-f]{6}") String accentColor,
                                   @NotBlank @Size(max = 100) String fontFamily,
                                   @PositiveOrZero @Max(50000000) long priceVnd, boolean visible,
                                   @Min(0) int displayOrder) { }
    public record PaymentOrderView(UUID id, long amountVnd, String status, String checkoutUrl, Instant expiresAt) { }
    public record ProfileRequest(@NotBlank @Size(min = 2, max = 80) String displayName, @Size(max = 500) String avatarUrl, LocalDate birthDate) { }
    public record NotificationView(UUID id, String type, String title, String message, String targetUrl, Instant createdAt, Instant readAt) { }
    public record NotificationFeed(List<NotificationView> notifications, long unreadCount) { }
}

package com.dearus.service;

import com.dearus.api.ApiDtos.PaymentOrderView;
import com.dearus.api.ApiDtos.StoreItemView;
import com.dearus.api.ApiMapper;
import com.dearus.domain.*;
import com.dearus.repository.CoupleItemRepository;
import com.dearus.repository.PaymentOrderRepository;
import com.dearus.repository.StoreItemRepository;
import com.dearus.security.AppPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.payos.PayOS;
import vn.payos.model.v2.paymentRequests.CreatePaymentLinkRequest;
import vn.payos.model.v2.paymentRequests.CreatePaymentLinkResponse;
import vn.payos.model.v2.paymentRequests.PaymentLinkItem;
import vn.payos.model.webhooks.WebhookData;
import jakarta.annotation.PreDestroy;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StoreService {
    private final CurrentAccountService current;
    private final StoreItemRepository items;
    private final CoupleItemRepository coupleItems;
    private final PaymentOrderRepository payments;
    private final NotificationService notifications;

    @Value("${app.frontend-url:http://localhost:5173}") private String frontendUrl;
    @Value("${app.payos.client-id:}") private String payosClientId;
    @Value("${app.payos.api-key:}") private String payosApiKey;
    @Value("${app.payos.checksum-key:}") private String payosChecksumKey;
    @Value("${app.payos.link-minutes:15}") private long payosLinkMinutes;
    private volatile PayOS sharedPayos;

    @Transactional(readOnly = true)
    public List<StoreItemView> catalog(AppPrincipal principal) {
        Couple couple = current.activeCouple(principal);
        Map<UUID, CoupleItem> owned = coupleItems.findAllByCouple_IdOrderByAcquiredAtDesc(couple.getId()).stream()
                .collect(Collectors.toMap(item -> item.getStoreItem().getId(), Function.identity()));
        Map<UUID, StoreItem> available = new java.util.LinkedHashMap<>();
        items.findAllByVisibleTrueOrderByDisplayOrderAscNameAsc().forEach(item -> available.put(item.getId(), item));
        owned.values().forEach(item -> available.putIfAbsent(item.getStoreItem().getId(), item.getStoreItem()));
        return available.values().stream().sorted(java.util.Comparator.comparingInt(StoreItem::getDisplayOrder).thenComparing(StoreItem::getName))
                .map(item -> ApiMapper.storeItem(item, owned.get(item.getId()))).toList();
    }

    @Transactional(readOnly = true)
    public List<StoreItemView> inventory(AppPrincipal principal) {
        Couple couple = current.activeCouple(principal);
        return coupleItems.findAllByCouple_IdOrderByAcquiredAtDesc(couple.getId()).stream()
                .map(owned -> ApiMapper.storeItem(owned.getStoreItem(), owned)).toList();
    }

    @Transactional
    public StoreItemView claimFree(UUID id, AppPrincipal principal) {
        Couple couple = current.activeCouple(principal);
        StoreItem item = visibleItem(id);
        if (item.getPriceVnd() != 0) throw ApiException.conflict("paid_item", "Vật phẩm này cần được thanh toán trước.");
        CoupleItem owned = coupleItems.findByCouple_IdAndStoreItem_Id(couple.getId(), id).orElseGet(() -> coupleItems.save(new CoupleItem(couple, item)));
        return ApiMapper.storeItem(item, owned);
    }

    @Transactional
    public StoreItemView apply(UUID id, boolean applied, AppPrincipal principal) {
        Couple couple = current.activeCouple(principal);
        CoupleItem owned = coupleItems.findByCouple_IdAndStoreItem_Id(couple.getId(), id)
                .orElseThrow(() -> ApiException.notFound("Bạn chưa sở hữu vật phẩm này."));
        if (owned.getStoreItem().getType() == StoreItemType.THEME && applied) {
            coupleItems.findAllByCouple_IdOrderByAcquiredAtDesc(couple.getId()).stream()
                    .filter(other -> other.getStoreItem().getType() == StoreItemType.THEME)
                    .forEach(other -> other.setApplied(false));
        }
        owned.setApplied(applied);
        return ApiMapper.storeItem(owned.getStoreItem(), owned);
    }

    @Transactional
    public PaymentOrderView purchase(UUID itemId, AppPrincipal principal) {
        Couple couple = current.activeCouple(principal);
        StoreItem item = visibleItem(itemId);
        if (item.getPriceVnd() <= 0) throw ApiException.conflict("free_item", "Vật phẩm miễn phí có thể nhận trực tiếp.");
        if (coupleItems.existsByCouple_IdAndStoreItem_Id(couple.getId(), itemId))
            throw ApiException.conflict("already_owned", "Không gian này đã sở hữu vật phẩm.");
        PayOS payOS = payOS();
        Instant expires = Instant.now().plus(Duration.ofMinutes(Math.max(5, Math.min(payosLinkMinutes, 60))));
        long orderCode = payments.nextOrderCode();
        PaymentOrder order = new PaymentOrder();
        order.setCouple(couple); order.setStoreItem(item); order.setOrderCode(orderCode);
        order.setAmountVnd(item.getPriceVnd()); order.setExpiresAt(expires);
        order = payments.saveAndFlush(order);
        String returnUrl = frontendUrl.replaceAll("/$", "") + "/?order=" + order.getId();
        String cancelUrl = returnUrl + "&payment=cancelled";
        String description = "DearUs " + orderCode;
        try {
            CreatePaymentLinkRequest request = CreatePaymentLinkRequest.builder()
                    .orderCode(orderCode).amount(item.getPriceVnd()).description(description)
                    .returnUrl(returnUrl).cancelUrl(cancelUrl)
                    .expiredAt(expires.getEpochSecond())
                    .item(PaymentLinkItem.builder().name(item.getName()).quantity(1).price(item.getPriceVnd()).build())
                    .build();
            CreatePaymentLinkResponse response = payOS.paymentRequests().create(request);
            order.setCheckoutUrl(response.getCheckoutUrl()); order.setPaymentLinkId(response.getPaymentLinkId());
            return ApiMapper.paymentOrder(payments.save(order));
        } catch (RuntimeException exception) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "payment_provider_error", "Không tạo được liên kết thanh toán. Vui lòng thử lại sau.");
        }
    }

    @Transactional(readOnly = true)
    public PaymentOrderView paymentStatus(UUID id, AppPrincipal principal) {
        Couple couple = current.activeCouple(principal);
        PaymentOrder order = payments.findByIdAndCouple_Id(id, couple.getId()).orElseThrow(() -> ApiException.notFound("Đơn hàng không tồn tại."));
        return ApiMapper.paymentOrder(order);
    }

    @Transactional
    public void processPayosWebhook(String rawBody) {
        WebhookData event;
        try { event = payOS().webhooks().verify(rawBody); }
        catch (RuntimeException exception) { throw ApiException.forbidden("Chữ ký webhook thanh toán không hợp lệ."); }
        if (event.getOrderCode() == null || event.getAmount() == null) throw ApiException.badRequest("invalid_payment", "Dữ liệu thanh toán chưa đầy đủ.");
        PaymentOrder order = payments.lockByOrderCode(event.getOrderCode()).orElseThrow(() -> ApiException.notFound("Đơn hàng không tồn tại."));
        if (order.getStatus() == PaymentStatus.PAID) return;
        if (order.getStatus() != PaymentStatus.PENDING || order.getExpiresAt().isBefore(Instant.now()))
            throw ApiException.conflict("payment_expired", "Đơn hàng không còn hiệu lực.");
        if (event.getAmount() != order.getAmountVnd() || !"00".equals(event.getCode()))
            throw ApiException.badRequest("payment_mismatch", "Thông tin thanh toán không khớp với đơn hàng.");
        order.setStatus(PaymentStatus.PAID); order.setPaidAt(Instant.now());
        coupleItems.findByCouple_IdAndStoreItem_Id(order.getCouple().getId(), order.getStoreItem().getId())
                .orElseGet(() -> coupleItems.save(new CoupleItem(order.getCouple(), order.getStoreItem())));
        notifications.send(order.getCouple().getPartnerA(), "ITEM_PURCHASED", "Đã thêm vật phẩm mới", "Không gian đã sở hữu “" + order.getStoreItem().getName() + "”.", "/");
        notifications.send(order.getCouple().getPartnerB(), "ITEM_PURCHASED", "Đã thêm vật phẩm mới", "Không gian đã sở hữu “" + order.getStoreItem().getName() + "”.", "/");
    }

    @Transactional
    public void expireOrders(Instant now) {
        payments.findAllByStatusAndExpiresAtBefore(PaymentStatus.PENDING, now).forEach(order -> order.setStatus(PaymentStatus.EXPIRED));
    }

    private StoreItem visibleItem(UUID id) {
        return items.findById(id).filter(StoreItem::isVisible).orElseThrow(() -> ApiException.notFound("Vật phẩm không còn trong cửa hàng."));
    }

    private PayOS payOS() {
        if (payosClientId.isBlank() || payosApiKey.isBlank() || payosChecksumKey.isBlank())
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "payment_not_configured", "Thanh toán payOS chưa được cấu hình.");
        PayOS client = sharedPayos;
        if (client != null) return client;
        synchronized (this) {
            if (sharedPayos == null) sharedPayos = new PayOS(payosClientId, payosApiKey, payosChecksumKey);
            return sharedPayos;
        }
    }

    @PreDestroy
    void closePayOS() { if (sharedPayos != null) sharedPayos.close(); }
}

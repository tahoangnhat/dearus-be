package com.dearus.api;

import com.dearus.api.ApiDtos.PaymentOrderView;
import com.dearus.api.ApiDtos.StoreItemView;
import com.dearus.security.AppPrincipal;
import com.dearus.service.StoreService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class StoreController {
    private final StoreService store;

    @GetMapping("/api/store/items")
    public List<StoreItemView> catalog(@AuthenticationPrincipal AppPrincipal principal) { return store.catalog(principal); }

    @GetMapping("/api/couple/items")
    public List<StoreItemView> inventory(@AuthenticationPrincipal AppPrincipal principal) { return store.inventory(principal); }

    @PostMapping("/api/couple/items/{id}/claim")
    public StoreItemView claim(@PathVariable UUID id, @AuthenticationPrincipal AppPrincipal principal) { return store.claimFree(id, principal); }

    @PutMapping("/api/couple/items/{id}/apply")
    public StoreItemView apply(@PathVariable UUID id, @Valid @RequestBody ApplyItem body, @AuthenticationPrincipal AppPrincipal principal) {
        return store.apply(id, body.applied(), principal);
    }

    @PostMapping("/api/couple/items/{id}/purchase")
    public PaymentOrderView purchase(@PathVariable UUID id, @AuthenticationPrincipal AppPrincipal principal) { return store.purchase(id, principal); }

    @GetMapping("/api/couple/payments/{id}")
    public PaymentOrderView paymentStatus(@PathVariable UUID id, @AuthenticationPrincipal AppPrincipal principal) { return store.paymentStatus(id, principal); }

    @PostMapping("/api/payments/payos/webhook")
    public Map<String, String> webhook(@RequestBody String rawBody) {
        store.processPayosWebhook(rawBody);
        return Map.of("code", "00", "message", "ok");
    }

    public record ApplyItem(boolean applied) { }
}

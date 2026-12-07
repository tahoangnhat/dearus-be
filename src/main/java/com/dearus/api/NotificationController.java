package com.dearus.api;

import com.dearus.api.ApiDtos.NotificationFeed;
import com.dearus.security.AppPrincipal;
import com.dearus.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {
    private final NotificationService notifications;

    @GetMapping public NotificationFeed list(@AuthenticationPrincipal AppPrincipal principal) { return notifications.list(principal); }
    @PostMapping("/{id}/read") public Map<String, String> markRead(@PathVariable UUID id, @AuthenticationPrincipal AppPrincipal principal) { notifications.markRead(id, principal); return Map.of("message", "Đã đánh dấu đã đọc."); }
    @PostMapping("/read-all") public Map<String, String> markAllRead(@AuthenticationPrincipal AppPrincipal principal) { notifications.markAllRead(principal); return Map.of("message", "Đã đánh dấu tất cả đã đọc."); }
}

package com.dearus.api;
import com.dearus.api.ApiDtos.AdminUserView;
import com.dearus.api.ApiDtos.LockRequest;
import com.dearus.security.AppPrincipal;
import com.dearus.service.AdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;
@RestController @RequestMapping("/api/admin") @RequiredArgsConstructor
public class AdminController {
    private final AdminService admins;
    @GetMapping("/users") public List<AdminUserView> users(@RequestParam(required = false) String q) { return admins.users(q); }
    @PatchMapping("/users/{id}/lock")
    public AdminUserView lock(@PathVariable UUID id, @Valid @RequestBody LockRequest body, @AuthenticationPrincipal AppPrincipal p) { return admins.setLocked(id, true, body.reason(), p); }
    @PatchMapping("/users/{id}/unlock")
    public AdminUserView unlock(@PathVariable UUID id, @Valid @RequestBody LockRequest body, @AuthenticationPrincipal AppPrincipal p) { return admins.setLocked(id, false, body.reason(), p); }
}

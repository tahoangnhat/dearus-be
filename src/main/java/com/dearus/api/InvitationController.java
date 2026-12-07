package com.dearus.api;
import com.dearus.api.ApiDtos.*;
import com.dearus.security.AppPrincipal;
import com.dearus.service.PairingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;
import java.util.UUID;
@RestController @RequestMapping("/api") @RequiredArgsConstructor
public class InvitationController {
    private final PairingService pairing;
    @PostMapping("/invitations")
    public InviteCreated create(@AuthenticationPrincipal AppPrincipal p) { return pairing.createInvite(p); }
    @GetMapping("/invitations/{token}/preview")
    public InvitePreview preview(@PathVariable String token) { return pairing.preview(token); }
    @PostMapping("/invitations/{token}/accept")
    public InviteAcceptResult accept(@PathVariable String token, @AuthenticationPrincipal AppPrincipal p) { return pairing.accept(token, p); }
    @PostMapping("/invitations/{token}/decline")
    public Map<String, String> decline(@PathVariable String token, @AuthenticationPrincipal AppPrincipal p) { pairing.decline(token, p); return Map.of("message", "Lời mời đã được từ chối."); }
    @DeleteMapping("/invitations/{token}")
    public Map<String, String> cancel(@PathVariable String token, @AuthenticationPrincipal AppPrincipal p) { pairing.cancel(token, p); return Map.of("message", "Lời mời đã được hủy."); }
    @GetMapping("/recovery/pending")
    public List<RecoveryView> pending(@AuthenticationPrincipal AppPrincipal p) { return pairing.pendingRecovery(p); }
    @PostMapping("/recovery/{id}/decision")
    public InviteAcceptResult decision(@PathVariable UUID id, @Valid @RequestBody RecoveryDecision body, @AuthenticationPrincipal AppPrincipal p) { return pairing.decideRecovery(id, body.restore(), p); }
}

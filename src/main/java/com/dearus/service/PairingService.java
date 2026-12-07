package com.dearus.service;
import com.dearus.api.ApiDtos.*;
import com.dearus.api.ApiMapper;
import com.dearus.domain.*;
import com.dearus.repository.*;
import com.dearus.security.AppPrincipal;
import com.dearus.security.TokenHashes;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
@Service @RequiredArgsConstructor
public class PairingService {
    private final CoupleInviteRepository invites;
    private final UserAccountRepository users;
    private final CoupleRepository couples;
    private final RecoveryRequestRepository recoveries;
    private final CurrentAccountService currentAccount;
    private final NotificationService notifications;
    @Value("${app.frontend-url:http://localhost:5173}") private String frontendUrl;

    @Transactional
    public InviteCreated createInvite(AppPrincipal principal) {
        UserAccount inviter = users.lockByIds(List.of(principal.id())).stream().findFirst().orElseThrow(() -> ApiException.unauthorized("Tài khoản không còn tồn tại."));
        if (inviter.getActiveCouple() != null) throw ApiException.conflict("already_paired", "Bạn đã ghép đôi.");
        invites.findAllByInviter_IdAndStatus(inviter.getId(), InviteStatus.ACTIVE).forEach(i -> i.setStatus(InviteStatus.CANCELED));
        String raw = TokenHashes.randomToken();
        Instant expires = Instant.now().plus(24, ChronoUnit.HOURS);
        invites.save(new CoupleInvite(TokenHashes.sha256(raw), inviter, expires));
        return new InviteCreated(raw, frontendUrl.replaceAll("/$", "") + "/invite/" + raw, expires);
    }

    @Transactional
    public InvitePreview preview(String rawToken) {
        CoupleInvite i = invites.findByTokenHash(TokenHashes.sha256(rawToken)).orElse(null);
        if (i == null) return new InvitePreview("", null, false, "Liên kết không tồn tại hoặc đã bị thay thế.");
        if (i.getStatus() != InviteStatus.ACTIVE) return new InvitePreview(i.getInviter().getDisplayName(), i.getExpiresAt(), false, "Lời mời này không còn hoạt động.");
        if (!i.getExpiresAt().isAfter(Instant.now())) {
            i.setStatus(InviteStatus.EXPIRED);
            return new InvitePreview(i.getInviter().getDisplayName(), i.getExpiresAt(), false, "Lời mời đã hết hạn. Hãy xin một liên kết mới.");
        }
        return new InvitePreview(i.getInviter().getDisplayName(), i.getExpiresAt(), true, "Lời mời còn hiệu lực.");
    }

    @Transactional
    public InviteAcceptResult accept(String rawToken, AppPrincipal principal) {
        CoupleInvite invite = invites.lockByTokenHash(TokenHashes.sha256(rawToken)).orElseThrow(() -> ApiException.notFound("Lời mời không tồn tại."));
        Instant now = Instant.now();
        if (invite.getStatus() != InviteStatus.ACTIVE) throw new ApiException(HttpStatus.GONE, "invite_used", "Lời mời đã được dùng hoặc bị hủy.");
        if (!invite.getExpiresAt().isAfter(now)) throw new ApiException(HttpStatus.GONE, "invite_expired", "Lời mời đã hết hạn.");
        if (invite.getInviter().getId().equals(principal.id())) throw ApiException.badRequest("self_invite", "Bạn không thể chấp nhận lời mời của chính mình.");
        List<UUID> ids = java.util.stream.Stream.of(invite.getInviter().getId(), principal.id()).sorted().toList();
        List<UserAccount> locked = users.lockByIds(ids);
        if (locked.size() != 2) throw ApiException.notFound("Không tìm thấy tài khoản trong lời mời.");
        UserAccount inviter = locked.stream().filter(u -> u.getId().equals(invite.getInviter().getId())).findFirst().orElseThrow();
        UserAccount invitee = locked.stream().filter(u -> u.getId().equals(principal.id())).findFirst().orElseThrow();
        if (inviter.getActiveCouple() != null) throw ApiException.conflict("inviter_already_paired", "Người mời đã ghép đôi với người khác.");
        if (invitee.getActiveCouple() != null) throw ApiException.conflict("already_paired", "Bạn đã thuộc một cặp đôi.");
        invite.setStatus(InviteStatus.ACCEPTED);
        invite.setAcceptedById(invitee.getId());
        List<Couple> old = couples.findRecoverable(inviter.getId(), invitee.getId(), now);
        if (!old.isEmpty()) {
            Couple archived = old.get(0);
            if (recoveries.findFirstByArchivedCouple_IdAndStatus(archived.getId(), RecoveryStatus.PENDING).isPresent())
                throw ApiException.conflict("recovery_pending", "Hai bạn đã có yêu cầu khôi phục đang chờ phản hồi.");
            RecoveryRequest recovery = new RecoveryRequest();
            recovery.setArchivedCouple(archived);
            recovery.setRequestedBy(invitee);
            recovery.setExpiresAt(now.plus(24, ChronoUnit.HOURS));
            recoveries.save(recovery);
            notifications.send(inviter, "RECOVERY_REQUESTED", "Có yêu cầu khôi phục không gian", invitee.getDisplayName() + " muốn kết nối lại và khôi phục không gian cũ.", "/");
            return new InviteAcceptResult(true, recovery.getId(), null);
        }
        Couple couple = createCouple(inviter, invitee);
        notifications.send(inviter, "INVITATION_ACCEPTED", "Lời mời đã được chấp nhận", invitee.getDisplayName() + " đã kết nối với bạn.", "/");
        return new InviteAcceptResult(false, null, ApiMapper.couple(couple));
    }

    @Transactional
    public void decline(String rawToken, AppPrincipal principal) {
        CoupleInvite invite = invites.findByTokenHash(TokenHashes.sha256(rawToken)).orElseThrow(() -> ApiException.notFound("Lời mời không tồn tại."));
        if (principal != null && invite.getInviter().getId().equals(principal.id())) throw ApiException.badRequest("inviter_cannot_decline", "Người mời có thể hủy lời mời của mình.");
        if (invite.getStatus() != InviteStatus.ACTIVE) throw new ApiException(HttpStatus.GONE, "invite_inactive", "Lời mời không còn hoạt động.");
        invite.setStatus(InviteStatus.DECLINED);
        notifications.send(invite.getInviter(), "INVITATION_DECLINED", "Lời mời chưa được chấp nhận", "Người nhận đã từ chối lời mời ghép đôi.", "/");
    }
    @Transactional
    public void cancel(String rawToken, AppPrincipal principal) {
        CoupleInvite invite = invites.findByTokenHash(TokenHashes.sha256(rawToken)).orElseThrow(() -> ApiException.notFound("Lời mời không tồn tại."));
        if (!invite.getInviter().getId().equals(principal.id())) throw ApiException.forbidden("Chỉ người tạo lời mời mới có thể hủy.");
        if (invite.getStatus() == InviteStatus.ACTIVE) invite.setStatus(InviteStatus.CANCELED);
    }
    @Transactional
    public List<RecoveryView> pendingRecovery(AppPrincipal principal) {
        UserAccount u = currentAccount.user(principal);
        return recoveries.findPendingForUser(RecoveryStatus.PENDING, u.getId()).stream()
                .filter(r -> r.getExpiresAt().isAfter(Instant.now())).map(r -> ApiMapper.recovery(r, u)).toList();
    }
    @Transactional
    public InviteAcceptResult decideRecovery(UUID id, boolean restore, AppPrincipal principal) {
        RecoveryRequest r = recoveries.findById(id).orElseThrow(() -> ApiException.notFound("Yêu cầu khôi phục không tồn tại."));
        if (r.getStatus() != RecoveryStatus.PENDING || !r.getExpiresAt().isAfter(Instant.now()))
            throw new ApiException(HttpStatus.GONE, "recovery_expired", "Yêu cầu khôi phục đã hết hạn.");
        Couple old = r.getArchivedCouple();
        UUID uid = principal.id();
        if (!old.getPartnerA().getId().equals(uid) && !old.getPartnerB().getId().equals(uid)) throw ApiException.forbidden("Bạn không thuộc không gian này.");
        List<UserAccount> locked = users.lockByIds(java.util.stream.Stream.of(old.getPartnerA().getId(), old.getPartnerB().getId()).sorted().toList());
        UserAccount a = locked.stream().filter(u -> u.getId().equals(old.getPartnerA().getId())).findFirst().orElseThrow();
        UserAccount b = locked.stream().filter(u -> u.getId().equals(old.getPartnerB().getId())).findFirst().orElseThrow();
        if (a.getActiveCouple() != null || b.getActiveCouple() != null) throw ApiException.conflict("already_paired", "Một trong hai người đã ghép đôi với người khác.");
        if (a.getId().equals(uid)) r.setPartnerARestore(restore); else r.setPartnerBRestore(restore);
        boolean declined = Boolean.FALSE.equals(r.getPartnerARestore()) || Boolean.FALSE.equals(r.getPartnerBRestore());
        boolean approved = Boolean.TRUE.equals(r.getPartnerARestore()) && Boolean.TRUE.equals(r.getPartnerBRestore());
        UserAccount other = a.getId().equals(uid) ? b : a;
        notifications.send(other, "RECOVERY_DECISION", "Có lựa chọn khôi phục mới", (restore ? "Người ấy chọn khôi phục" : "Người ấy chọn bắt đầu không gian mới") + ".", "/");
        if (!declined && !approved) return new InviteAcceptResult(true, r.getId(), null);
        Couple selected;
        if (approved) {
            old.setArchivedAt(null); old.setArchiveUntil(null); old.setPublicEnabled(false); old.setPublicTokenHash(null);
            r.setStatus(RecoveryStatus.RESTORED); selected = old;
        } else {
            selected = createCouple(a, b);
            r.setStatus(RecoveryStatus.NEW_SPACE);
        }
        a.setActiveCouple(selected); b.setActiveCouple(selected); users.saveAll(List.of(a, b));
        String resultMessage = approved ? "Không gian cũ đã được khôi phục." : "Hai bạn sẽ bắt đầu một không gian mới.";
        notifications.send(a, "RECOVERY_FINISHED", "Đã xử lý yêu cầu khôi phục", resultMessage, "/");
        notifications.send(b, "RECOVERY_FINISHED", "Đã xử lý yêu cầu khôi phục", resultMessage, "/");
        return new InviteAcceptResult(false, null, ApiMapper.couple(selected));
    }
    private Couple createCouple(UserAccount a, UserAccount b) {
        Couple c = couples.save(new Couple(a, b));
        a.setActiveCouple(c); b.setActiveCouple(c); users.saveAll(List.of(a, b));
        return c;
    }
}

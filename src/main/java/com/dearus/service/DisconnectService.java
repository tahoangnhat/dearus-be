package com.dearus.service;
import com.dearus.api.ApiDtos.DisconnectView;
import com.dearus.api.ApiMapper;
import com.dearus.domain.*;
import com.dearus.repository.*;
import com.dearus.security.AppPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
@Service @RequiredArgsConstructor
public class DisconnectService {
    private final CurrentAccountService current;
    private final DisconnectRequestRepository requests;
    private final UserAccountRepository users;
    private final AuthSessionRepository sessions;
    private final NotificationService notifications;
    @Transactional
    public DisconnectView request(AppPrincipal p) {
        Couple c = current.activeCouple(p);
        if (requests.findFirstByCouple_IdAndStatusOrderByCreatedAtDesc(c.getId(), DisconnectStatus.PENDING)
                .filter(r -> r.getExpiresAt().isAfter(Instant.now())).isPresent())
            throw ApiException.conflict("disconnect_pending", "Đang có yêu cầu kết thúc kết nối chờ phản hồi.");
        DisconnectRequest r = new DisconnectRequest();
        UserAccount requester = current.user(p);
        UserAccount partner = c.getPartnerA().getId().equals(requester.getId()) ? c.getPartnerB() : c.getPartnerA();
        r.setCouple(c); r.setRequester(requester); r.setExpiresAt(Instant.now().plus(24, ChronoUnit.HOURS));
        notifications.send(partner, "DISCONNECT_REQUEST", "Có yêu cầu kết thúc kết nối", requester.getDisplayName() + " muốn kết thúc kết nối. Hãy phản hồi trong 24 giờ.", "/");
        return ApiMapper.disconnect(requests.save(r));
    }
    @Transactional
    public DisconnectView decide(java.util.UUID id, boolean accept, AppPrincipal p) {
        DisconnectRequest r = requests.findById(id).orElseThrow(() -> ApiException.notFound("Yêu cầu không tồn tại."));
        if (r.getStatus() != DisconnectStatus.PENDING || !r.getExpiresAt().isAfter(Instant.now()))
            throw ApiException.conflict("request_expired", "Yêu cầu đã hết hạn.");
        Couple c = r.getCouple(); UserAccount responder = current.user(p);
        boolean isMember = c.getPartnerA().getId().equals(responder.getId()) || c.getPartnerB().getId().equals(responder.getId());
        if (!isMember || r.getRequester().getId().equals(responder.getId()))
            throw ApiException.forbidden("Chỉ người còn lại trong cặp mới có thể phản hồi.");
        r.setRespondedAt(Instant.now());
        if (!accept) { r.setStatus(DisconnectStatus.DECLINED); notifications.send(r.getRequester(), "DISCONNECT_DECLINED", "Yêu cầu kết nối bị từ chối", responder.getDisplayName() + " chưa đồng ý kết thúc kết nối.", "/"); return ApiMapper.disconnect(r); }
        r.setStatus(DisconnectStatus.ACCEPTED); archive(c);
        notifications.send(r.getRequester(), "DISCONNECT_ACCEPTED", "Kết nối đã kết thúc", responder.getDisplayName() + " đã đồng ý. Không gian được giữ trong 30 ngày để khôi phục.", "/");
        return ApiMapper.disconnect(r);
    }
    @Transactional
    public DeleteAccountResult deleteAccount(AppPrincipal p) {
        UserAccount user = current.user(p); Couple couple = user.getActiveCouple(); Instant now = Instant.now();
        if (couple == null) {
            user.setDeletedAt(now); user.setLocked(true); sessions.deleteAllByUser_Id(user.getId());
            return new DeleteAccountResult(false, "Tài khoản đã được xóa.");
        }
        DisconnectRequest pending = requests.findFirstByCouple_IdAndStatusOrderByCreatedAtDesc(couple.getId(), DisconnectStatus.PENDING)
                .filter(r -> r.getExpiresAt().isAfter(now)).orElse(null);
        if (pending != null && !pending.getRequester().getId().equals(user.getId())) {
            pending.setStatus(DisconnectStatus.ACCEPTED); pending.setRespondedAt(now); archive(couple);
            notifications.send(pending.getRequester(), "DISCONNECT_ACCEPTED", "Tài khoản đã đồng ý kết thúc kết nối", "Việc xóa tài khoản được tính là đồng ý. Không gian được giữ trong 30 ngày.", "/");
        } else if (pending == null) {
            DisconnectRequest created = new DisconnectRequest();
            created.setCouple(couple); created.setRequester(user); created.setRequesterDeletedAccount(true);
            created.setExpiresAt(now.plus(24, ChronoUnit.HOURS)); requests.save(created);
            UserAccount partner = couple.getPartnerA().getId().equals(user.getId()) ? couple.getPartnerB() : couple.getPartnerA();
            notifications.send(partner, "ACCOUNT_DELETION_CONSENT", "Người kia đã xóa tài khoản", "Việc xóa tài khoản được tính là đồng ý kết thúc. Bạn chỉ cần xác nhận hủy kết nối trong 24 giờ.", "/");
        } else {
            pending.setRequesterDeletedAccount(true);
            UserAccount partner = couple.getPartnerA().getId().equals(user.getId()) ? couple.getPartnerB() : couple.getPartnerA();
            notifications.send(partner, "ACCOUNT_DELETION_CONSENT", "Người kia đã xóa tài khoản", "Việc xóa tài khoản được tính là đồng ý kết thúc. Hãy xác nhận yêu cầu đang chờ.", "/");
        }
        user.setDeletedAt(now); user.setLocked(true); sessions.deleteAllByUser_Id(user.getId());
        return new DeleteAccountResult(true, "Tài khoản đã được xóa. Người còn lại cần xác nhận kết thúc kết nối.");
    }
    private void archive(Couple c) {
        Instant now = Instant.now();
        c.setArchivedAt(now); c.setArchiveUntil(now.plus(30, ChronoUnit.DAYS));
        c.setPublicEnabled(false); c.setPublicTokenHash(null);
        List<UserAccount> members = users.lockByIds(java.util.stream.Stream.of(c.getPartnerA().getId(), c.getPartnerB().getId()).sorted().toList());
        members.forEach(u -> u.setActiveCouple(null)); users.saveAll(members);
    }
    public record DeleteAccountResult(boolean awaitingPartner, String message) { }
}

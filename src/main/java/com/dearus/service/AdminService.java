package com.dearus.service;
import com.dearus.api.ApiDtos.AdminUserView;
import com.dearus.domain.AdminAudit;
import com.dearus.domain.Couple;
import com.dearus.domain.UserAccount;
import com.dearus.repository.AdminAuditRepository;
import com.dearus.repository.UserAccountRepository;
import com.dearus.security.AppPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;
@Service @RequiredArgsConstructor
public class AdminService {
    private final UserAccountRepository users;
    private final AdminAuditRepository audits;
    private final NotificationService notifications;
    @Transactional(readOnly = true)
    public List<AdminUserView> users(String query) {
        String q = query == null ? "" : query.trim().toLowerCase();
        return users.findAll(PageRequest.of(0, 200, Sort.by(Sort.Direction.DESC, "createdAt"))).stream()
                .filter(u -> q.isBlank() || u.getEmail().toLowerCase().contains(q) || u.getDisplayName().toLowerCase().contains(q)).map(this::view).toList();
    }
    @Transactional
    public AdminUserView setLocked(UUID id, boolean locked, String reason, AppPrincipal actorPrincipal) {
        UserAccount actor = users.findById(actorPrincipal.id()).orElseThrow(() -> ApiException.unauthorized("Tài khoản quản trị không tồn tại."));
        if (actor.getId().equals(id) && locked) throw ApiException.badRequest("cannot_lock_self", "Không thể tự khóa tài khoản quản trị đang sử dụng.");
        UserAccount subject = users.findById(id).orElseThrow(() -> ApiException.notFound("Tài khoản không tồn tại."));
        subject.setLocked(locked);
        Couple activeCouple = subject.getActiveCouple();
        if (locked && activeCouple != null && activeCouple.isPublicEnabled()) {
            activeCouple.setPublicEnabled(false); activeCouple.setPublicTokenHash(null);
            UserAccount partner = activeCouple.getPartnerA().getId().equals(subject.getId()) ? activeCouple.getPartnerB() : activeCouple.getPartnerA();
            notifications.send(partner, "PUBLIC_DISABLED", "Trang công khai tạm dừng", "Trang công khai đã tắt trong khi tài khoản thành viên được quản trị kiểm tra.", "/");
        }
        AdminAudit audit = new AdminAudit(); audit.setActor(actor); audit.setSubject(subject); audit.setAction(locked ? "LOCK" : "UNLOCK"); audit.setReason(reason.trim());
        audits.save(audit); return view(subject);
    }
    private AdminUserView view(UserAccount u) {
        return new AdminUserView(u.getId(), u.getEmail(), u.getDisplayName(), u.getRole().name(), u.isLocked(),
                u.getActiveCouple() == null ? null : u.getActiveCouple().getId(), u.getCreatedAt());
    }
}

package com.dearus.service;
import com.dearus.domain.Couple;
import com.dearus.domain.UserAccount;
import com.dearus.repository.CoupleRepository;
import com.dearus.repository.UserAccountRepository;
import com.dearus.security.AppPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
@Service @RequiredArgsConstructor
public class CurrentAccountService {
    private final UserAccountRepository users;
    private final CoupleRepository couples;
    public UserAccount user(AppPrincipal principal) {
        return users.findById(principal.id()).orElseThrow(() -> ApiException.unauthorized("Tài khoản không còn tồn tại."));
    }
    public Couple activeCouple(AppPrincipal principal) {
        if (principal.coupleId() == null) throw ApiException.conflict("not_paired", "Bạn chưa ghép đôi.");
        Couple couple = couples.findById(principal.coupleId()).orElseThrow(() -> ApiException.notFound("Không gian không còn tồn tại."));
        if (couple.getArchivedAt() != null) throw ApiException.conflict("couple_archived", "Không gian đang chờ xóa.");
        return couple;
    }
}

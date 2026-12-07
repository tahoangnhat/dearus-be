package com.dearus.service;

import com.dearus.api.ApiDtos.ProfileRequest;
import com.dearus.api.ApiDtos.UserView;
import com.dearus.api.ApiMapper;
import com.dearus.domain.UserAccount;
import com.dearus.repository.UserAccountRepository;
import com.dearus.security.AppPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class ProfileService {
    private final UserAccountRepository users;

    @Transactional
    public UserView update(ProfileRequest request, AppPrincipal principal) {
        UserAccount user = users.findById(principal.id()).orElseThrow(() -> ApiException.unauthorized("Tài khoản không còn tồn tại."));
        if (request.birthDate() != null && request.birthDate().isAfter(LocalDate.now())) throw ApiException.badRequest("invalid_birth_date", "Ngày sinh không thể ở tương lai.");
        String avatar = request.avatarUrl() == null || request.avatarUrl().isBlank() ? null : request.avatarUrl().trim();
        if (avatar != null) {
            try {
                URI uri = URI.create(avatar);
                if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null) throw ApiException.badRequest("invalid_avatar_url", "Ảnh đại diện cần liên kết HTTPS.");
            } catch (IllegalArgumentException exception) {
                throw ApiException.badRequest("invalid_avatar_url", "Liên kết ảnh đại diện không hợp lệ.");
            }
        }
        user.setDisplayName(request.displayName().trim()); user.setAvatarUrl(avatar); user.setBirthDate(request.birthDate());
        return ApiMapper.user(user);
    }
}

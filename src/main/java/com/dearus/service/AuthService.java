package com.dearus.service;
import com.dearus.domain.AuthSession;
import com.dearus.domain.UserAccount;
import com.dearus.repository.AuthSessionRepository;
import com.dearus.repository.UserAccountRepository;
import com.dearus.security.TokenHashes;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
@Service @RequiredArgsConstructor
public class AuthService {
    private final UserAccountRepository users;
    private final AuthSessionRepository sessions;
    private final PasswordEncoder passwordEncoder;
    @Value("${app.security.session-hours:168}") private long sessionHours;
    @Transactional
    public IssuedSession register(String email, String displayName, String password) {
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        if (users.findByEmailIgnoreCase(normalizedEmail).isPresent()) throw ApiException.conflict("email_taken", "Email này đã được đăng ký.");
        return issue(users.save(new UserAccount(normalizedEmail, displayName.trim(), passwordEncoder.encode(password))));
    }
    @Transactional
    public IssuedSession login(String email, String password) {
        UserAccount user = users.findByEmailIgnoreCase(email.trim()).orElseThrow(() -> ApiException.unauthorized("Email hoặc mật khẩu chưa đúng."));
        if (user.isLocked() || user.getDeletedAt() != null) throw ApiException.forbidden("Tài khoản hiện không thể đăng nhập.");
        if (!passwordEncoder.matches(password, user.getPasswordHash())) throw ApiException.unauthorized("Email hoặc mật khẩu chưa đúng.");
        return issue(user);
    }
    private IssuedSession issue(UserAccount user) {
        String rawToken = TokenHashes.randomToken();
        Instant expiresAt = Instant.now().plus(sessionHours, ChronoUnit.HOURS);
        sessions.save(new AuthSession(TokenHashes.sha256(rawToken), user, expiresAt));
        return new IssuedSession(rawToken, expiresAt, user);
    }
    @Transactional public void logout(String rawToken) { if (rawToken != null && !rawToken.isBlank()) sessions.deleteById(TokenHashes.sha256(rawToken)); }
    public record IssuedSession(String rawToken, Instant expiresAt, UserAccount user) { }
}

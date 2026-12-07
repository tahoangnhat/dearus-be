package com.dearus.api;
import com.dearus.api.ApiDtos.*;
import com.dearus.domain.UserAccount;
import com.dearus.repository.UserAccountRepository;
import com.dearus.security.AppPrincipal;
import com.dearus.security.TokenHashes;
import com.dearus.service.ApiException;
import com.dearus.service.AuthService;
import com.dearus.service.DisconnectService;
import com.dearus.service.ProfileService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.time.Duration;
import java.util.Map;
@RestController @RequestMapping("/api/auth") @RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;
    private final UserAccountRepository users;
    private final DisconnectService disconnects;
    private final ProfileService profiles;
    @Value("${app.security.session-cookie:DEARUS_SESSION}") private String sessionCookie;
    @Value("${app.security.csrf-cookie:DEARUS_XSRF}") private String csrfCookie;
    @Value("${app.security.secure-cookie:false}") private boolean secureCookie;
    @Value("${app.security.session-hours:168}") private long sessionHours;
    @GetMapping("/csrf")
    public CsrfResponse csrf(jakarta.servlet.http.HttpServletResponse response) {
        String token = TokenHashes.randomToken();
        response.addHeader("Set-Cookie", ResponseCookie.from(csrfCookie, token).path("/").httpOnly(false).secure(secureCookie).sameSite("Lax").maxAge(Duration.ofHours(12)).build().toString());
        return new CsrfResponse(token);
    }
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request, jakarta.servlet.http.HttpServletResponse response) {
        AuthService.IssuedSession issued = authService.register(request.email(), request.displayName(), request.password());
        setSessionCookie(response, issued.rawToken(), Duration.ofHours(sessionHours));
        return ResponseEntity.ok(new AuthResponse(view(issued.user())));
    }
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request, jakarta.servlet.http.HttpServletResponse response) {
        AuthService.IssuedSession issued = authService.login(request.email(), request.password());
        setSessionCookie(response, issued.rawToken(), Duration.ofHours(sessionHours));
        return ResponseEntity.ok(new AuthResponse(view(issued.user())));
    }
    @GetMapping("/me")
    public AuthResponse me(@AuthenticationPrincipal AppPrincipal principal) {
        UserAccount user = users.findById(principal.id()).orElseThrow(() -> ApiException.unauthorized("Tài khoản không còn tồn tại."));
        return new AuthResponse(view(user));
    }
    @PostMapping("/logout")
    public Map<String, String> logout(HttpServletRequest request, jakarta.servlet.http.HttpServletResponse response) {
        authService.logout(cookieValue(request, sessionCookie));
        setSessionCookie(response, "", Duration.ZERO);
        return Map.of("message", "Đã đăng xuất.");
    }
    @DeleteMapping("/account")
    public DisconnectService.DeleteAccountResult deleteAccount(@AuthenticationPrincipal AppPrincipal p) {
        return disconnects.deleteAccount(p);
    }
    @PutMapping("/profile")
    public AuthResponse updateProfile(@Valid @RequestBody ProfileRequest request, @AuthenticationPrincipal AppPrincipal p) {
        return new AuthResponse(profiles.update(request, p));
    }
    private void setSessionCookie(jakarta.servlet.http.HttpServletResponse response, String value, Duration maxAge) {
        response.addHeader("Set-Cookie", ResponseCookie.from(sessionCookie, value).httpOnly(true).secure(secureCookie).path("/").sameSite("Lax").maxAge(maxAge).build().toString());
    }
    private String cookieValue(HttpServletRequest request, String name) {
        var cookies = request.getCookies();
        if (cookies == null) return null;
        for (var cookie : cookies) if (name.equals(cookie.getName())) return cookie.getValue();
        return null;
    }
    public static UserView view(UserAccount user) {
        return ApiMapper.user(user);
    }
}

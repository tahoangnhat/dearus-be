package com.dearus.security;

import com.dearus.domain.AuthSession;
import com.dearus.domain.UserAccount;
import com.dearus.repository.AuthSessionRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.time.Instant;
import java.util.List;

public class RequestSecurityFilter extends OncePerRequestFilter {
    private final AuthSessionRepository sessions;
    private final String sessionCookie;
    private final String csrfCookie;
    private final String csrfHeader;

    public RequestSecurityFilter(AuthSessionRepository sessions, String sessionCookie, String csrfCookie, String csrfHeader) {
        this.sessions = sessions;
        this.sessionCookie = sessionCookie;
        this.csrfCookie = csrfCookie;
        this.csrfHeader = csrfHeader;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return "/api/payments/payos/webhook".equals(request.getRequestURI());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (isMutation(request) && !csrfMatches(request)) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding(java.nio.charset.StandardCharsets.UTF_8.name());
            response.getWriter().write("{\"code\":\"csrf_invalid\",\"message\":\"Phiên bảo mật đã hết hạn. Hãy tải lại trang.\"}");
            return;
        }

        String rawToken = cookie(request, sessionCookie);
        if (rawToken != null && !rawToken.isBlank()) {
            sessions.findByTokenHashAndExpiresAtAfter(TokenHashes.sha256(rawToken), Instant.now()).ifPresent(session -> {
                UserAccount user = session.getUser();
                if (!user.isLocked() && user.getDeletedAt() == null) {
                    AppPrincipal principal = new AppPrincipal(user.getId(), user.getEmail(), user.getDisplayName(),
                            user.getRole(), user.getActiveCouple() == null ? null : user.getActiveCouple().getId());
                    var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()));
                    var authentication = new UsernamePasswordAuthenticationToken(principal, null, authorities);
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
            });
        }
        chain.doFilter(request, response);
    }

    private boolean isMutation(HttpServletRequest request) {
        return !("GET".equals(request.getMethod()) || "HEAD".equals(request.getMethod()) ||
                "OPTIONS".equals(request.getMethod()) || "TRACE".equals(request.getMethod()));
    }

    private boolean csrfMatches(HttpServletRequest request) {
        String fromCookie = cookie(request, csrfCookie);
        String fromHeader = request.getHeader(csrfHeader);
        return fromCookie != null && fromHeader != null && java.security.MessageDigest.isEqual(
                fromCookie.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                fromHeader.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    private String cookie(HttpServletRequest request, String name) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) return null;
        for (Cookie cookie : cookies) if (name.equals(cookie.getName())) return cookie.getValue();
        return null;
    }
}

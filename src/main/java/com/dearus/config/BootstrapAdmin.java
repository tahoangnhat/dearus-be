package com.dearus.config;

import com.dearus.domain.Role;
import com.dearus.domain.UserAccount;
import com.dearus.repository.UserAccountRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class BootstrapAdmin {
    @Bean
    ApplicationRunner createBootstrapAdmin(UserAccountRepository users, PasswordEncoder encoder,
            @Value("${app.bootstrap-admin.email:}") String email,
            @Value("${app.bootstrap-admin.password:}") String password) {
        return args -> {
            if (email.isBlank() || password.isBlank()) return;
            if (password.length() < 12) throw new IllegalStateException("Bootstrap admin password must be at least 12 characters.");
            users.findByEmailIgnoreCase(email).orElseGet(() -> {
                UserAccount admin = new UserAccount(email, "DearUs Admin", encoder.encode(password));
                admin.setRole(Role.ADMIN);
                return users.save(admin);
            });
        };
    }
}

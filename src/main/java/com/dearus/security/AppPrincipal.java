package com.dearus.security;

import com.dearus.domain.Role;
import java.util.UUID;

public record AppPrincipal(UUID id, String email, String displayName, Role role, UUID coupleId) { }

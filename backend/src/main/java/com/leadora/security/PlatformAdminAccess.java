package com.leadora.security;

import com.leadora.domain.Role;
import com.leadora.domain.User;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class PlatformAdminAccess {
    private final UUID userId;

    public PlatformAdminAccess(@Value("${PLATFORM_ADMIN_USER_ID:}") String configuredId) {
        this.userId = configuredId.isBlank() ? null : UUID.fromString(configuredId.trim());
    }

    public boolean isPlatformAdmin(User user) {
        return userId != null && userId.equals(user.getId()) && user.getRole() == Role.ADMIN;
    }

    public void requirePlatformAdmin(AuthUser user) {
        if (user == null || userId == null || !userId.equals(user.userId()) || !"ADMIN".equals(user.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Platform admin access required");
        }
    }
}

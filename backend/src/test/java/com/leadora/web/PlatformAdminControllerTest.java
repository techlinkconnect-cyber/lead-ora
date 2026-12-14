package com.leadora.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.leadora.config.SecurityConfig;
import com.leadora.domain.Role;
import com.leadora.repo.UserRepository;
import com.leadora.security.AuthUser;
import com.leadora.security.JwtAuthFilter;
import com.leadora.security.JwtService;
import com.leadora.security.PlatformAdminAccess;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(PlatformAdminController.class)
@Import({SecurityConfig.class, JwtAuthFilter.class, PlatformAdminAccess.class})
@TestPropertySource(properties = "PLATFORM_ADMIN_USER_ID=7ab21271-2e95-4425-95e3-1d376a124e21")
class PlatformAdminControllerTest {
    private static final UUID DESIGNATED_ID = UUID.fromString("7ab21271-2e95-4425-95e3-1d376a124e21");
    @Autowired private MockMvc mvc;
    @MockBean private UserRepository users;
    @MockBean private JwtService jwt;

    private UsernamePasswordAuthenticationToken principal(UUID id, String role) {
        return new UsernamePasswordAuthenticationToken(new AuthUser(id, UUID.randomUUID(), role, 0), null,
                List.of(new SimpleGrantedAuthority("ROLE_" + role)));
    }

    @Test
    void designatedAdminCanViewAdminDetailsAcrossWorkspaces() throws Exception {
        UserRepository.AdminDetails row = org.mockito.Mockito.mock(UserRepository.AdminDetails.class);
        when(row.getName()).thenReturn("Owner");
        when(row.getEmail()).thenReturn("owner@example.test");
        when(row.getCompany()).thenReturn("Example");
        when(row.getRole()).thenReturn(Role.ADMIN);
        when(users.findAdminDetails(eq(Role.ADMIN), any())).thenReturn(new PageImpl<>(List.of(row), PageRequest.of(0, 25), 1));

        mvc.perform(get("/api/platform/admins").with(authentication(principal(DESIGNATED_ID, "ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].name").value("Owner"))
                .andExpect(jsonPath("$.items[0].email").value("owner@example.test"))
                .andExpect(jsonPath("$.items[0].company").value("Example"))
                .andExpect(jsonPath("$.total").value(1));
    }

    @Test
    void rejectsOtherAdminsAndDemotedDesignatedUser() throws Exception {
        mvc.perform(get("/api/platform/admins").with(authentication(principal(UUID.randomUUID(), "ADMIN"))))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/platform/admins").with(authentication(principal(DESIGNATED_ID, "MEMBER"))))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/platform/admins")).andExpect(status().isUnauthorized());
        verify(users, never()).findAdminDetails(any(), any());
    }
}

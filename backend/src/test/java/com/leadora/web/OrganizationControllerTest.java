package com.leadora.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.leadora.config.SecurityConfig;
import com.leadora.repo.UserRepository;
import com.leadora.security.AuthUser;
import com.leadora.security.JwtAuthFilter;
import com.leadora.security.JwtService;
import com.leadora.service.AuthService;
import com.leadora.web.Dtos.OrganizationDto;
import com.leadora.web.Dtos.UpdateOrganizationRequest;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, JwtAuthFilter.class})
class OrganizationControllerTest {
    @Autowired private MockMvc mvc;
    @MockBean private AuthService auth;
    @MockBean private JwtService jwt;
    @MockBean private UserRepository users;
    private final UUID orgId = UUID.randomUUID();

    private UsernamePasswordAuthenticationToken principal(String role) {
        return new UsernamePasswordAuthenticationToken(new AuthUser(UUID.randomUUID(), orgId, role, 0), null,
                List.of(new SimpleGrantedAuthority("ROLE_" + role)));
    }

    @Test
    void adminUpdatesOwnOrganization() throws Exception {
        when(auth.updateOrganization(eq(orgId), any(UpdateOrganizationRequest.class)))
                .thenReturn(new OrganizationDto("New name"));

        mvc.perform(patch("/api/organization").with(authentication(principal("ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"New name\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("New name"));

        verify(auth).updateOrganization(orgId, new UpdateOrganizationRequest("New name"));
    }

    @Test
    void memberCannotUpdateOrganization() throws Exception {
        mvc.perform(patch("/api/organization").with(authentication(principal("MEMBER")))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"New name\"}"))
                .andExpect(status().isForbidden());

        verify(auth, never()).updateOrganization(any(), any());
    }

    @Test
    void unauthenticatedUserCannotUpdateOrganization() throws Exception {
        mvc.perform(patch("/api/organization")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"New name\"}"))
                .andExpect(status().isUnauthorized());

        verify(auth, never()).updateOrganization(any(), any());
    }

    @Test
    void rejectsBlankAndOverlongNames() throws Exception {
        for (String name : List.of("   ", "a".repeat(201))) {
            mvc.perform(patch("/api/organization").with(authentication(principal("ADMIN")))
                            .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"" + name + "\"}"))
                    .andExpect(status().isBadRequest());
        }
        verify(auth, never()).updateOrganization(any(), any());
    }
}

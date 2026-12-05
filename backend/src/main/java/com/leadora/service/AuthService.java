package com.leadora.service;

import com.leadora.domain.Organization;
import com.leadora.domain.Role;
import com.leadora.domain.User;
import com.leadora.repo.OrganizationRepository;
import com.leadora.repo.UserRepository;
import com.leadora.security.JwtService;
import com.leadora.web.ApiException;
import com.leadora.web.Dtos.*;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final UserRepository users;
    private final OrganizationRepository orgs;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthService(UserRepository users, OrganizationRepository orgs, PasswordEncoder encoder, JwtService jwt) {
        this.users = users; this.orgs = orgs; this.encoder = encoder; this.jwt = jwt;
    }

    @Transactional
    public AuthResponse register(RegisterRequest r) {
        if (users.existsByEmailIgnoreCase(r.email())) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists");
        }
        Organization org = new Organization();
        org.setName(r.organizationName().trim());
        org = orgs.save(org);
        User u = newUser(org.getId(), r.name(), r.email(), r.password(), Role.ADMIN);
        return new AuthResponse(jwt.generate(u), UserDto.from(u), org.getName());
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest r) {
        User u = users.findByEmailIgnoreCase(r.email())
                .filter(x -> encoder.matches(r.password(), x.getPasswordHash()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Incorrect email or password"));
        return new AuthResponse(jwt.generate(u), UserDto.from(u), orgName(u.getOrganizationId()));
    }

    @Transactional(readOnly = true)
    public AuthResponse me(UUID userId) {
        User u = users.findById(userId).orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Session expired"));
        return new AuthResponse(null, UserDto.from(u), orgName(u.getOrganizationId()));
    }

    @Transactional(readOnly = true)
    public List<UserDto> team(UUID orgId) {
        return users.findByOrganizationIdOrderByCreatedAtAsc(orgId).stream().map(UserDto::from).toList();
    }

    @Transactional
    public UserDto addMember(UUID orgId, CreateUserRequest r) {
        if (users.existsByEmailIgnoreCase(r.email())) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists");
        }
        Role role = "ADMIN".equalsIgnoreCase(r.role()) ? Role.ADMIN : Role.MEMBER;
        return UserDto.from(newUser(orgId, r.name(), r.email(), r.password(), role));
    }

    private User newUser(UUID orgId, String name, String email, String password, Role role) {
        User u = new User();
        u.setOrganizationId(orgId);
        u.setName(name.trim());
        u.setEmail(email.trim().toLowerCase());
        u.setPasswordHash(encoder.encode(password));
        u.setRole(role);
        return users.save(u);
    }

    private String orgName(UUID orgId) {
        return orgs.findById(orgId).map(Organization::getName).orElse("");
    }
}

package com.leadora.security;

import java.util.UUID;

/** Authenticated principal extracted from the JWT. */
public record AuthUser(UUID userId, UUID organizationId, String role, int tokenVersion) {}

package com.billbridge.security;

import java.util.Set;
import java.util.UUID;

/** The authenticated principal placed in the SecurityContext (loaded fresh from the DB on every request). */
public record AuthenticatedUser(UUID id, String email, Set<String> roles) {}


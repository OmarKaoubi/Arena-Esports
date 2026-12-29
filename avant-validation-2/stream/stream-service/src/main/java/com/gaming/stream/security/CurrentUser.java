package com.gaming.stream.security;

import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.UUID;

/** Identity taken from the validated token only, never from the request body. */
public record CurrentUser(UUID id, String name, boolean admin) {

    public static CurrentUser from(JwtAuthenticationToken auth) {
        String username = auth.getToken().getClaimAsString("preferred_username");
        boolean admin = auth.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        String subject = auth.getToken().getSubject();
        return new CurrentUser(UUID.fromString(subject), username != null ? username : subject, admin);
    }
}

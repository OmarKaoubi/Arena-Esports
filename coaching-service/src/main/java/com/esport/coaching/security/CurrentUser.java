package com.esport.coaching.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

/** Lit l'identité de l'utilisateur connecté directement dans le token JWT. */
public final class CurrentUser {

    private CurrentUser() {}

    /** Le "sub" du token = l'identifiant unique Keycloak, partagé par TOUS les microservices. */
    public static String id() {
        return jwt().getSubject();
    }

    /** Le nom lisible, par exemple "coach1". */
    public static String username() {
        return jwt().getClaimAsString("preferred_username");
    }

    public static boolean hasRole(String role) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_" + role));
    }

    private static Jwt jwt() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Jwt jwt))
            throw new IllegalStateException("Aucun utilisateur authentifié");
        return jwt;
    }
}
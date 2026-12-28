package com.esport.match_tournament_service.security;

import com.esport.match_tournament_service.enums.PlayerStatus;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

/**
 * Refuse (403) toute requête d'un compte bloqué ou supprimé, même avec un jeton encore valide :
 * un blocage est effectif en quelques secondes, sans attendre l'expiration du jeton.
 */
public class AccountStatusFilter extends OncePerRequestFilter {

    private final AccountStatusCache statuses;

    public AccountStatusFilter(AccountStatusCache statuses) {
        this.statuses = statuses;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Jwt jwt) {
            PlayerStatus status = statuses.statusOf(jwt.getSubject());
            if (status != PlayerStatus.ACTIVE) {
                String message = status == PlayerStatus.BLOCKED
                        ? "Your account has been blocked by an administrator"
                        : "This account has been deleted";
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                response.setContentType("application/json");
                response.setCharacterEncoding(StandardCharsets.UTF_8.name());
                response.getWriter().write("{\"timestamp\":\"" + LocalDateTime.now() + "\",\"status\":403,"
                        + "\"error\":\"Forbidden\",\"message\":\"" + message + "\"}");
                return;
            }
        }
        chain.doFilter(request, response);
    }
}

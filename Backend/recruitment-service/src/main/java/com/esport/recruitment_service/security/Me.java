package com.esport.recruitment_service.security;

import com.esport.recruitment_service.entity.Application;
import com.esport.recruitment_service.entity.Opening;
import com.esport.recruitment_service.exception.ForbiddenException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

/**
 * L'utilisateur connecté, lu dans le jeton Keycloak, et ce qu'il a le droit de faire.
 * En mode libre (esport.security.enabled=false) personne n'est connecté : tout est permis, comme avant.
 */
@Component
public class Me {

    private final boolean secured;

    public Me(@Value("${esport.security.enabled:false}") boolean secured) {
        this.secured = secured;
    }

    /** Le "sub" du jeton : identifiant du joueur dans tous les microservices. Null en mode libre ou pour un visiteur. */
    public String id() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getPrincipal() instanceof Jwt jwt ? jwt.getSubject() : null;
    }

    /** Le joueur qui postule : toujours l'utilisateur connecté. En mode libre, celui de la requête. */
    public String applicant(String requested) {
        if (!secured) {
            if (requested == null || requested.isBlank()) {
                throw new IllegalArgumentException("playerId : ne doit pas être vide");
            }
            return requested;
        }
        if (requested != null && !requested.isBlank() && !requested.equals(id())) {
            throw new ForbiddenException("Tu ne peux postuler que pour toi-même");
        }
        return id();
    }

    /** L'offre est-elle à moi ? (ADMIN : toutes) */
    public boolean manages(Opening opening) {
        return !secured || isAdmin() || (opening.getRecruiterId() != null && opening.getRecruiterId().equals(id()));
    }

    public void checkManages(Opening opening) {
        if (!manages(opening)) {
            throw new ForbiddenException("Cette offre appartient à un autre recruteur");
        }
    }

    public boolean isApplicant(Application application) {
        return !secured || application.getPlayerId().equals(id());
    }

    /** Une candidature n'est visible que par le joueur et par le recruteur de l'offre. */
    public boolean sees(Application application) {
        return isApplicant(application) || manages(application.getOpening());
    }

    private boolean isAdmin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }
}

package com.esport.match_tournament_service.identity;

import java.util.Set;

/** Annuaire des comptes (Keycloak) : l'application ne stocke aucun mot de passe, elle pilote les comptes via cette interface. */
public interface UserDirectory {

    /** Active ou désactive le compte (un compte désactivé ne peut plus se connecter). Sans effet si le compte n'existe plus. */
    void setEnabled(String userId, boolean enabled);

    /** Ferme toutes les sessions ouvertes du compte. */
    void logout(String userId);

    /** Supprime définitivement le compte. Sans effet si le compte n'existe plus. */
    void delete(String userId);

    /** Rôles effectifs du compte (vide si le compte n'existe plus). */
    Set<String> realmRoles(String userId);
}

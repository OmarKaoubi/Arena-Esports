package com.esport.match_tournament_service.enums;

public enum PlayerStatus {
    /** Compte normal. */
    ACTIVE,
    /** Compte bloqué par un admin : connexion impossible, requêtes refusées. Réversible. */
    BLOCKED,
    /** Compte supprimé : identifiants effacés, profil anonymisé (l'historique des matchs est conservé). */
    DELETED
}

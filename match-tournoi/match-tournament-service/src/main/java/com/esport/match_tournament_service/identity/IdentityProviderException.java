package com.esport.match_tournament_service.identity;

/** Keycloak est injoignable ou a refusé l'opération : l'action est annulée, rien n'est modifié côté application. */
public class IdentityProviderException extends RuntimeException {
    public IdentityProviderException(String message, Throwable cause) {
        super(message, cause);
    }
}

package com.esport.coaching.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Règles de réservation qui dépendent de l'endroit où tourne le service.
 * walletRequired = true (par défaut) : le portefeuille (wallet-service) est vérifié avant chaque réservation.
 * false (variable WALLET_REQUIRED=false) : sans wallet-service, la réservation ne dépend pas des coins.
 */
@Component
public class BookingRules {

    private final boolean walletRequired;

    public BookingRules(@Value("${coaching.wallet.required:true}") boolean walletRequired) {
        this.walletRequired = walletRequired;
    }

    public boolean walletRequired() {
        return walletRequired;
    }
}

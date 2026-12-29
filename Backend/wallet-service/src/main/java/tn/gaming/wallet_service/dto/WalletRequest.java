package tn.gaming.wallet_service.dto;

import jakarta.validation.constraints.*;

/** Portefeuille ouvert à la main par l'administrateur. */
public record WalletRequest(
        @NotBlank(message = "playerId est obligatoire") @Size(max = 64) String playerId,
        @PositiveOrZero(message = "Le solde ne peut pas être négatif") int balance
) {
}

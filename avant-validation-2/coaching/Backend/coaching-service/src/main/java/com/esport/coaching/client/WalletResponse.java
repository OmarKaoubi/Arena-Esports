package com.esport.coaching.client;

/** Ce que renvoie wallet-service (Arij) : GET /api/wallets/player/{playerId}. Les autres champs sont ignorés. */
public record WalletResponse(
        Long id,
        String playerId,
        Integer balance
) {
}
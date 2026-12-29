package tn.gaming.wallet_service.controller;

import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.web.bind.annotation.*;
import tn.gaming.wallet_service.entity.Wallet;
import tn.gaming.wallet_service.service.WalletService;

/**
 * Débit et crédit demandés par store-inventory-service (achat, remboursement).
 * Un joueur ne doit jamais pouvoir se créditer lui-même : la gateway refuse /internal/** et le port n'est pas publié.
 */
@Hidden
@RestController
@RequestMapping("/internal/wallets/player/{playerId}")
public class InternalWalletController {

    private final WalletService service;

    public InternalWalletController(WalletService service) {
        this.service = service;
    }

    @PutMapping("/debit")
    public Wallet debit(@PathVariable String playerId, @RequestParam int amount) {
        return service.debit(playerId, amount);
    }

    @PutMapping("/credit")
    public Wallet credit(@PathVariable String playerId, @RequestParam int amount) {
        return service.credit(playerId, amount);
    }
}

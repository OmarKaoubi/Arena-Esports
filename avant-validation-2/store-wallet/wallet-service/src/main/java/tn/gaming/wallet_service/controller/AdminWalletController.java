package tn.gaming.wallet_service.controller;

import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.*;
import tn.gaming.wallet_service.entity.Wallet;
import tn.gaming.wallet_service.entity.WalletTransaction;
import tn.gaming.wallet_service.repository.WalletTransactionRepository;
import tn.gaming.wallet_service.service.WalletService;

import java.util.List;

@RestController
@RequestMapping("/api/wallets/admin")
public class AdminWalletController {

    private final WalletService service;
    private final WalletTransactionRepository transactions;

    public AdminWalletController(WalletService service, WalletTransactionRepository transactions) {
        this.service = service;
        this.transactions = transactions;
    }

    // 💰 Ajouter des coins à un joueur (son portefeuille est ouvert s'il n'en a pas encore)
    @PostMapping("/credit")
    public Wallet credit(@RequestParam String playerId, @RequestParam int amount) {
        service.reward(playerId, amount, "ADMIN_CREDIT", "Crédit de l'administrateur", null);
        return service.findByPlayer(playerId);
    }

    // 📜 Toutes les transactions, dans l'ordre d'arrivée
    @GetMapping("/transactions")
    public List<WalletTransaction> transactions() {
        return transactions.findAll(Sort.by("id"));
    }

    // 👛 Tous les wallets
    @GetMapping("/wallets")
    public List<Wallet> wallets() {
        return service.findAll();
    }
}

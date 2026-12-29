package tn.gaming.wallet_service.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.gaming.wallet_service.dto.WalletRequest;
import tn.gaming.wallet_service.entity.Wallet;
import tn.gaming.wallet_service.entity.WalletTransaction;
import tn.gaming.wallet_service.repository.WalletTransactionRepository;
import tn.gaming.wallet_service.security.Me;
import tn.gaming.wallet_service.service.WalletService;

import java.util.List;

@RestController
@RequestMapping("/api/wallets")
@Tag(name = "Wallets", description = "Portefeuilles des joueurs")
public class WalletController {

    private final WalletService service;
    private final WalletTransactionRepository transactions;

    public WalletController(WalletService service, WalletTransactionRepository transactions) {
        this.service = service;
        this.transactions = transactions;
    }

    @GetMapping
    public List<Wallet> getAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public Wallet getById(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Wallet create(@Valid @RequestBody WalletRequest request) {
        return service.create(request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @GetMapping("/player/{playerId}")
    public Wallet getByPlayer(@PathVariable String playerId) {
        Me.check(playerId);
        // le portefeuille du joueur s'ouvre à sa première visite ; un ADMIN qui consulte n'en crée pas
        return Me.is(playerId) ? service.open(playerId) : service.findByPlayer(playerId);
    }

    @PutMapping("/player/{playerId}/debit")
    public Wallet debit(@PathVariable String playerId, @RequestParam int amount) {
        return service.debit(playerId, amount);
    }

    @PutMapping("/player/{playerId}/credit")
    public Wallet credit(@PathVariable String playerId, @RequestParam int amount) {
        return service.credit(playerId, amount);
    }

    /** Historique alimenté de façon asynchrone par les événements RabbitMQ. */
    @GetMapping("/player/{playerId}/transactions")
    public List<WalletTransaction> getTransactions(@PathVariable String playerId) {
        Me.check(playerId);
        return transactions.findByPlayerIdOrderByIdDesc(playerId);
    }
}

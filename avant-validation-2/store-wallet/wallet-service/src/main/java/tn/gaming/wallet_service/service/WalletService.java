package tn.gaming.wallet_service.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import tn.gaming.wallet_service.entity.Wallet;
import tn.gaming.wallet_service.entity.WalletTransaction;
import tn.gaming.wallet_service.repository.WalletRepository;
import tn.gaming.wallet_service.repository.WalletTransactionRepository;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class WalletService {

    private final WalletRepository repo;
    private final WalletTransactionRepository transactions;
    private final TransactionTemplate tx;
    private final int welcomeCoins;

    public WalletService(WalletRepository repo, WalletTransactionRepository transactions, PlatformTransactionManager manager,
                         @Value("${wallet.welcome-coins:500}") int welcomeCoins) {
        this.repo = repo;
        this.transactions = transactions;
        this.tx = new TransactionTemplate(manager);
        this.welcomeCoins = welcomeCoins;
    }

    public List<Wallet> findAll() {
        return repo.findAll();
    }

    public Wallet findById(Long id) {
        return repo.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Wallet introuvable : " + id));
    }

    public Wallet create(Wallet w) {
        if (w.getPlayerId() == null || w.getPlayerId().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "playerId est obligatoire");
        }
        if (w.getBalance() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le solde ne peut pas être négatif");
        }
        if (repo.findByPlayerId(w.getPlayerId()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce joueur a déjà un wallet");
        }
        w.setId(null);
        return repo.save(w);
    }

    public void delete(Long id) {
        findById(id);          // 404 si le wallet n'existe pas
        repo.deleteById(id);
    }

    private void checkAmount(int amount) {
        if (amount <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le montant doit être positif");
        }
    }

    public Wallet findByPlayer(String playerId) {
        return repo.findByPlayerId(playerId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Wallet introuvable"));
    }

    /** Le portefeuille du joueur, ouvert avec les coins de bienvenue à sa première utilisation. */
    public Wallet open(String playerId) {
        return repo.findByPlayerId(playerId).orElseGet(() -> {
            try {
                return tx.execute(s -> {
                    Wallet w = new Wallet();
                    w.setPlayerId(playerId);
                    w.setBalance(welcomeCoins);
                    Wallet saved = repo.saveAndFlush(w);
                    if (welcomeCoins > 0) record(playerId, "WELCOME", "Coins de bienvenue", welcomeCoins, null);
                    return saved;
                });
            } catch (DataIntegrityViolationException alreadyOpened) {   // ouvert au même instant par une autre requête
                return findByPlayer(playerId);
            }
        });
    }

    // Retirer des coins (appelé par le store lors d'un achat)
    public Wallet debit(String playerId, int amount) {
        checkAmount(amount);
        open(playerId);
        return tx.execute(s -> {
            Wallet w = locked(playerId);
            if (w.getBalance() < amount) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Solde insuffisant");
            }
            w.setBalance(w.getBalance() - amount);
            return repo.save(w);
        });
    }

    // Ajouter des coins (remboursement)
    public Wallet credit(String playerId, int amount) {
        checkAmount(amount);
        open(playerId);
        return tx.execute(s -> add(playerId, amount));
    }

    /**
     * Ajoute des coins et l'écrit dans l'historique, en une seule transaction.
     * reference (facultative) rend l'opération unique : faux si elle a déjà été faite.
     */
    public boolean reward(String playerId, int amount, String type, String label, String reference) {
        checkAmount(amount);
        open(playerId);
        return Boolean.TRUE.equals(tx.execute(s -> {
            Wallet w = locked(playerId);            // le verrou met aussi en file deux livraisons du même événement
            if (reference != null && transactions.existsByReference(reference)) return false;
            w.setBalance(Math.addExact(w.getBalance(), amount));
            repo.save(w);
            record(playerId, type, label, amount, reference);
            return true;
        }));
    }

    private Wallet add(String playerId, int amount) {
        Wallet w = locked(playerId);
        w.setBalance(Math.addExact(w.getBalance(), amount));
        return repo.save(w);
    }

    private Wallet locked(String playerId) {
        return repo.lockByPlayerId(playerId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Wallet introuvable"));
    }

    private void record(String playerId, String type, String label, int amount, String reference) {
        WalletTransaction t = new WalletTransaction();
        t.setPlayerId(playerId);
        t.setType(type);
        t.setItemName(label);
        t.setAmount(amount);
        t.setReference(reference);
        t.setOccurredAt(LocalDateTime.now());
        t.setReceivedAt(LocalDateTime.now());
        transactions.save(t);
    }
}

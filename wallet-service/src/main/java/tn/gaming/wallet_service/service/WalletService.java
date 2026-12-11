package tn.gaming.wallet_service.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tn.gaming.wallet_service.entity.Wallet;
import tn.gaming.wallet_service.repository.WalletRepository;

import java.util.List;

@Service
public class WalletService {

    private final WalletRepository repo;

    public WalletService(WalletRepository repo) {
        this.repo = repo;
    }

    public List<Wallet> findAll() {
        return repo.findAll();
    }

    public Wallet findById(Long id) {
        return repo.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Wallet introuvable : " + id));
    }

    public Wallet create(Wallet w) {
        if (w.getPlayerId() == null) {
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

    public Wallet findByPlayer(Long playerId) {
        return repo.findByPlayerId(playerId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Wallet introuvable"));
    }

    // Retirer des coins (appelé par le store lors d'un achat)
    public Wallet debit(Long playerId, int amount) {
        checkAmount(amount);
        Wallet w = findByPlayer(playerId);
        if (w.getBalance() < amount) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Solde insuffisant");
        }
        w.setBalance(w.getBalance() - amount);
        return repo.save(w);
    }

    // Ajouter des coins (remboursement)
    public Wallet credit(Long playerId, int amount) {
        checkAmount(amount);
        Wallet w = findByPlayer(playerId);
        w.setBalance(w.getBalance() + amount);
        return repo.save(w);
    }
}
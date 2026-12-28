package tn.gaming.wallet_service.controller;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/wallets/admin")
public class AdminWalletController {

    private final JdbcTemplate jdbc;

    public AdminWalletController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // 💰 Ajouter des coins à un joueur
    @PostMapping("/credit")
    public Map<String, Object> credit(@RequestParam Long playerId, @RequestParam Double amount) {
        int updated = jdbc.update("UPDATE wallet SET balance = balance + ? WHERE player_id = ?", amount, playerId);
        if (updated == 0) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.NOT_FOUND, "Aucun wallet pour le joueur " + playerId);
        }
        return jdbc.queryForMap("SELECT * FROM wallet WHERE player_id = ?", playerId);
    }

    // 📜 Toutes les transactions (créées par RabbitMQ)
    @GetMapping("/transactions")
    public List<Map<String, Object>> transactions() {
        return jdbc.queryForList("SELECT * FROM wallet_transaction");
    }

    // 👛 Tous les wallets
    @GetMapping("/wallets")
    public List<Map<String, Object>> wallets() {
        return jdbc.queryForList("SELECT * FROM wallet");
    }
}

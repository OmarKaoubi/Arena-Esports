package tn.gaming.wallet_service.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import tn.gaming.wallet_service.entity.Wallet;
import tn.gaming.wallet_service.repository.WalletRepository;

/** Portefeuilles d'exemple (joueurs 1 et 2). Pas dans la plateforme : chaque compte y a le sien. */
@Configuration
@Profile("!platform")
public class DataLoader {

    @Bean
    CommandLineRunner seedWallets(WalletRepository repo) {
        return args -> {
            if (repo.count() > 0) return;
            repo.save(wallet("1", 1000));
            repo.save(wallet("2", 200));
        };
    }

    private Wallet wallet(String playerId, int balance) {
        Wallet w = new Wallet();
        w.setPlayerId(playerId);
        w.setBalance(balance);
        return w;
    }
}

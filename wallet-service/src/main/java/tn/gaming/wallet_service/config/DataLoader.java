package tn.gaming.wallet_service.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tn.gaming.wallet_service.entity.Wallet;
import tn.gaming.wallet_service.repository.WalletRepository;

@Configuration
public class DataLoader {

    @Bean
    CommandLineRunner seedWallets(WalletRepository repo) {
        return args -> {
            if (repo.count() > 0) return;
            repo.save(wallet(1L, 1000));
            repo.save(wallet(2L, 200));
        };
    }

    private Wallet wallet(Long playerId, int balance) {
        Wallet w = new Wallet();
        w.setPlayerId(playerId);
        w.setBalance(balance);
        return w;
    }
}

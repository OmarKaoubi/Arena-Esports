package tn.gaming.wallet_service.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.gaming.wallet_service.entity.Wallet;

import java.util.Optional;

public interface WalletRepository extends JpaRepository<Wallet, Long> {
    Optional<Wallet> findByPlayerId(Long playerId);
}
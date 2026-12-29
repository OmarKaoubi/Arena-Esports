package tn.gaming.wallet_service.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.gaming.wallet_service.entity.WalletTransaction;

import java.util.List;

public interface WalletTransactionRepository extends JpaRepository<WalletTransaction, Long> {
    List<WalletTransaction> findByPlayerIdOrderByIdDesc(String playerId);
    boolean existsByReference(String reference);
}

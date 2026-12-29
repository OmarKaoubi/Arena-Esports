package tn.gaming.wallet_service.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import tn.gaming.wallet_service.entity.Wallet;

import java.util.Optional;

public interface WalletRepository extends JpaRepository<Wallet, Long> {
    Optional<Wallet> findByPlayerId(String playerId);

    /** Verrouille la ligne : deux achats au même moment ne peuvent pas dépenser deux fois les mêmes coins. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select w from Wallet w where w.playerId = :playerId")
    Optional<Wallet> lockByPlayerId(String playerId);
}

package tn.gaming.store_inventory_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;
import tn.gaming.store_inventory_service.dto.WalletDto;

// Appel du wallet-service via Eureka (nom du service enregistré)
@FeignClient(name = "wallet-service")
public interface WalletClient {

    @GetMapping("/api/wallets/player/{playerId}")
    WalletDto getByPlayer(@PathVariable("playerId") Long playerId);

    @PutMapping("/api/wallets/player/{playerId}/debit")
    WalletDto debit(@PathVariable("playerId") Long playerId, @RequestParam("amount") int amount);

    @PutMapping("/api/wallets/player/{playerId}/credit")
    WalletDto credit(@PathVariable("playerId") Long playerId, @RequestParam("amount") int amount);
}

package tn.gaming.store_inventory_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;
import tn.gaming.store_inventory_service.dto.WalletDto;

// Appel du wallet-service via Eureka (nom du service enregistré)
@FeignClient(name = "wallet-service")
public interface WalletClient {

    // /internal : débit et crédit réservés aux microservices, jamais accessibles par la gateway
    @PutMapping("/internal/wallets/player/{playerId}/debit")
    WalletDto debit(@PathVariable("playerId") String playerId, @RequestParam("amount") int amount);

    @PutMapping("/internal/wallets/player/{playerId}/credit")
    WalletDto credit(@PathVariable("playerId") String playerId, @RequestParam("amount") int amount);
}

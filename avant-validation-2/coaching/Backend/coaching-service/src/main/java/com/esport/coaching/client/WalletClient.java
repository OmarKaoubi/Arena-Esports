package com.esport.coaching.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * 📞 Communication SYNCHRONE Coaching → wallet-service (Arij).
 * "wallet-service" est retrouvé grâce à Eureka (pas d'adresse en dur).
 */
@FeignClient(name = "wallet-service", fallbackFactory = WalletClientFallback.class)
public interface WalletClient {

    @GetMapping("/api/wallets/player/{playerId}")
    WalletResponse getByPlayer(@PathVariable("playerId") String playerId);
}
package com.esport.recruitment_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Client OpenFeign : appelle player-service par son nom Eureka,
 * sans URL ni port écrits en dur.
 */
@FeignClient(name = "player-service")
public interface PlayerClient {

    @GetMapping("/api/players/{id}")
    PlayerDto getPlayer(@PathVariable("id") Long id);
}

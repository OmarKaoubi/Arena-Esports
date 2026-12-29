package com.esport.match_tournament_service.admin;

import com.esport.match_tournament_service.security.AccountStatusCache;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * API interne, lue par la gateway (qui refuse /internal/** aux navigateurs) : un compte bloqué ou supprimé est ainsi refusé
 * par tous les microservices, même avec un jeton encore valide. Ne donne que le statut.
 */
@RestController
public class InternalAccountController {

    private final AccountStatusCache statuses;

    public InternalAccountController(AccountStatusCache statuses) {
        this.statuses = statuses;
    }

    @GetMapping("/internal/accounts/{id}/status")
    public Map<String, String> status(@PathVariable String id) {
        return Map.of("status", statuses.statusOf(id).name());
    }
}

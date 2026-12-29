package com.esport.coaching.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * 📞 Communication SYNCHRONE Coaching → recruitment-service (Yasmine).
 * Sert à savoir si le joueur appartient à une organisation (candidature ACCEPTED).
 */
@FeignClient(name = "recruitment-service", fallbackFactory = RecruitmentClientFallback.class)
public interface RecruitmentClient {

    @GetMapping("/api/applications")
    List<ApplicationSummary> findByPlayer(@RequestParam("playerId") String playerId);
}
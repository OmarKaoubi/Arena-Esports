package com.esport.coaching.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Appel SYNCHRONE vers profile-service.
 * name = le nom dans Eureka → aucune URL en dur.
 */
@FeignClient(name = "profile-service", fallbackFactory = ProfileClientFallback.class, primary = false)
public interface ProfileClient {

    @GetMapping("/api/profiles/coaches/{coachId}/validation")
    CoachValidationResponse getCoachValidation(@PathVariable("coachId") String coachId);
}
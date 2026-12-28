package com.esport.coaching.client;

import com.esport.coaching.exception.ServiceUnavailableException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/** Plan B : exécuté par le circuit breaker si profile-service est en panne ou trop lent. */
@Slf4j
@Component
public class ProfileClientFallback implements FallbackFactory<ProfileClient> {

    @Override
    public ProfileClient create(Throwable cause) {
        return coachId -> {
            log.warn("profile-service indisponible : {}", cause.toString());
            throw new ServiceUnavailableException("Service profil indisponible, réessayez plus tard");
        };
    }
}
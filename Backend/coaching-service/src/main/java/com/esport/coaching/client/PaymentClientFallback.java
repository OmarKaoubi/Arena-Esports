package com.esport.coaching.client;

import com.esport.coaching.exception.ServiceUnavailableException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class PaymentClientFallback implements FallbackFactory<PaymentClient> {

    @Override
    public PaymentClient create(Throwable cause) {
        return request -> {
            log.warn("payment-service indisponible : {}", cause.toString());
            throw new ServiceUnavailableException("Service de paiement indisponible, réservation annulée");
        };
    }
}
package com.esport.coaching.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/** Appel SYNCHRONE vers payment-service. */
@FeignClient(name = "payment-service", fallbackFactory = PaymentClientFallback.class, primary = false)
public interface PaymentClient {

    @PostMapping("/api/payments")
    PaymentResponse pay(@RequestBody PaymentRequest request);
}
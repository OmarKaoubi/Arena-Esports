package com.esport.coaching.client;

/** status = "SUCCEEDED" | "PENDING" | "FAILED" */
public record PaymentResponse(String paymentId, String status) {}
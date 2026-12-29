package com.esport.coaching.entity;

public enum PaymentStatus {
    UNPAID,
    PAID,
    FAILED,
    REFUNDED   // ⬇️ NOUVEAU : remboursé après annulation
}
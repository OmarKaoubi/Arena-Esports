package com.esport.coaching.dto;

import jakarta.validation.constraints.NotNull;

public record BookingRequest(
        @NotNull Long offerId,
        @NotNull Long slotId
) {}
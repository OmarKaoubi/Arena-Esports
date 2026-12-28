package com.esport.coaching.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record SlotRequest(
        @NotNull @Future LocalDateTime startAt,
        @NotNull @Future LocalDateTime endAt
) {}
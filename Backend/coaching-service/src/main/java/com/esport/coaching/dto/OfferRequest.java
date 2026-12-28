package com.esport.coaching.dto;

import com.esport.coaching.entity.OfferLevel;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record OfferRequest(
        @NotNull Long gameId,
        @NotBlank @Size(max = 120) String title,
        @Size(max = 2000) String description,
        @NotNull OfferLevel level,
        @NotNull @DecimalMin("0.0") BigDecimal price,
        @NotNull @Min(15) @Max(240) Integer durationMinutes
) {}
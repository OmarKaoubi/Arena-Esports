package com.esport.rating_service.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record EloRequest(@NotNull @Min(100) @Max(3000) Integer elo) {
}

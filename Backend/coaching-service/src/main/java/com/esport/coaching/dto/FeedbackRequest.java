package com.esport.coaching.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Ce que le joueur envoie pour noter une séance. */
public record FeedbackRequest(

        @NotNull(message = "La note est obligatoire")
        @Min(value = 1, message = "La note minimale est 1")
        @Max(value = 5, message = "La note maximale est 5")
        Integer rating,

        @Size(max = 1000, message = "Le commentaire ne doit pas dépasser 1000 caractères")
        String comment
) {
}
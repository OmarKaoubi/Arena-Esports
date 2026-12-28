package com.esport.coaching.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Ce que le coach envoie pour écrire (ou modifier) une fiche de progression. */
public record ProgressNoteRequest(

        @Size(max = 1000, message = "Les points forts ne doivent pas dépasser 1000 caractères")
        String strengths,

        @NotBlank(message = "Le champ 'à améliorer' est obligatoire")
        @Size(max = 1000, message = "Le champ 'à améliorer' ne doit pas dépasser 1000 caractères")
        String toImprove,

        @Size(max = 500, message = "L'objectif ne doit pas dépasser 500 caractères")
        String nextGoal
) {
}
package com.esport.match_tournament_service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Modification de son propre profil (tous les rôles). */
public record ProfileUpdateRequest(
        @NotBlank @Size(min = 2, max = 50) String displayName,
        @Size(max = 500) String bio
) {
}

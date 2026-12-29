package tn.gaming.store_inventory_service.dto;

import jakarta.validation.constraints.*;
import tn.gaming.store_inventory_service.entity.ItemType;

/** Objet créé ou modifié par l'administrateur. L'identifiant et la photo ne passent jamais par ici. */
public record StoreItemRequest(
        @NotBlank(message = "Le nom est obligatoire") @Size(max = 100) String name,
        @Size(max = 255) String description,
        @NotNull(message = "Le type est obligatoire") ItemType type,
        @NotNull(message = "Le prix est obligatoire") @Positive(message = "Le prix doit être positif") Integer price,
        Boolean available,
        /* jeu du catalogue NexusPlay auquel l'objet est lié (facultatif) */
        @Positive Long gameId,
        /* visuel du catalogue des jeux, affiché tant qu'aucune photo n'est envoyée */
        @Size(max = 255) @Pattern(regexp = "/games/[\\w./-]+", message = "doit commencer par /games/") String artworkUrl
) {
}

package tn.gaming.store_inventory_service.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tn.gaming.store_inventory_service.dto.PurchaseRequest;
import tn.gaming.store_inventory_service.entity.InventoryItem;
import tn.gaming.store_inventory_service.service.InventoryService;

import java.util.List;

/**
 * Les en-têtes X-User-Roles et X-Player-Id sont ajoutés par l'API Gateway à partir du jeton Keycloak.
 * Un PLAYER ne peut agir que sur son propre inventaire ; un ADMIN peut agir sur tous.
 * (Sans ces en-têtes — appel direct depuis Swagger en développement — aucune restriction.)
 */
@RestController
@RequestMapping("/api/inventory")
@Tag(name = "Inventory", description = "Achats et inventaire des joueurs")
public class InventoryController {

    private static final String ROLES = "X-User-Roles";
    private static final String PLAYER = "X-Player-Id";

    private final InventoryService service;

    public InventoryController(InventoryService service) {
        this.service = service;
    }

    @Operation(summary = "Inventaire d'un joueur")
    @GetMapping("/player/{playerId}")
    public List<InventoryItem> getByPlayer(@PathVariable Long playerId,
                                           @Parameter(hidden = true) @RequestHeader(value = ROLES, required = false) String roles,
                                           @Parameter(hidden = true) @RequestHeader(value = PLAYER, required = false) Long me) {
        checkOwner(playerId, roles, me);
        return service.findByPlayer(playerId);
    }

    @GetMapping("/{id}")
    public InventoryItem getById(@PathVariable Long id,
                                 @Parameter(hidden = true) @RequestHeader(value = ROLES, required = false) String roles,
                                 @Parameter(hidden = true) @RequestHeader(value = PLAYER, required = false) Long me) {
        InventoryItem inv = service.findById(id);
        checkOwner(inv.getPlayerId(), roles, me);
        return inv;
    }

    @Operation(summary = "Acheter un objet (débite le wallet du joueur)")
    @PostMapping("/purchase")
    @ResponseStatus(HttpStatus.CREATED)
    public InventoryItem purchase(@RequestBody PurchaseRequest req,
                                  @Parameter(hidden = true) @RequestHeader(value = ROLES, required = false) String roles,
                                  @Parameter(hidden = true) @RequestHeader(value = PLAYER, required = false) Long me) {
        checkOwner(req.getPlayerId(), roles, me);
        return service.purchase(req);
    }

    @PutMapping("/{id}/equip")
    public InventoryItem equip(@PathVariable Long id,
                               @Parameter(hidden = true) @RequestHeader(value = ROLES, required = false) String roles,
                               @Parameter(hidden = true) @RequestHeader(value = PLAYER, required = false) Long me) {
        checkOwner(service.findById(id).getPlayerId(), roles, me);
        return service.equip(id);
    }

    @PutMapping("/{id}/unequip")
    public InventoryItem unequip(@PathVariable Long id,
                                 @Parameter(hidden = true) @RequestHeader(value = ROLES, required = false) String roles,
                                 @Parameter(hidden = true) @RequestHeader(value = PLAYER, required = false) Long me) {
        checkOwner(service.findById(id).getPlayerId(), roles, me);
        return service.unequip(id);
    }

    @Operation(summary = "Rembourser un objet (crédite le wallet du joueur)")
    @DeleteMapping("/{id}/refund")
    public void refund(@PathVariable Long id,
                       @Parameter(hidden = true) @RequestHeader(value = ROLES, required = false) String roles,
                       @Parameter(hidden = true) @RequestHeader(value = PLAYER, required = false) Long me) {
        checkOwner(service.findById(id).getPlayerId(), roles, me);
        service.refund(id);
    }

    private void checkOwner(Long playerId, String roles, Long me) {
        if (roles == null) return;                                  // appel direct (hors gateway)
        if (List.of(roles.split(",")).contains("ADMIN")) return;    // l'admin peut tout faire
        if (me == null || !me.equals(playerId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Vous ne pouvez agir que sur votre propre inventaire");
        }
    }
}

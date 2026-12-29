package tn.gaming.store_inventory_service.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.gaming.store_inventory_service.dto.PurchaseRequest;
import tn.gaming.store_inventory_service.entity.InventoryItem;
import tn.gaming.store_inventory_service.entity.StoreItem;
import tn.gaming.store_inventory_service.security.Me;
import tn.gaming.store_inventory_service.service.InventoryService;

import java.util.List;

/**
 * L'identité vient du jeton Keycloak : un PLAYER ne peut agir que sur son propre inventaire ; un ADMIN peut agir sur tous.
 */
@RestController
@RequestMapping("/api/inventory")
@Tag(name = "Inventory", description = "Achats et inventaire des joueurs")
public class InventoryController {

    private final InventoryService service;

    public InventoryController(InventoryService service) {
        this.service = service;
    }

    @Operation(summary = "Inventaire d'un joueur")
    @GetMapping("/player/{playerId}")
    public List<InventoryItem> getByPlayer(@PathVariable String playerId) {
        Me.check(playerId);
        return service.findByPlayer(playerId);
    }

    @Operation(summary = "Objets équipés d'un joueur (public : affichés sur son profil)")
    @GetMapping("/player/{playerId}/equipped")
    public List<StoreItem> equipped(@PathVariable String playerId) {
        return service.equipped(playerId);
    }

    @GetMapping("/{id}")
    public InventoryItem getById(@PathVariable Long id) {
        InventoryItem inv = service.findById(id);
        Me.check(inv.getPlayerId());
        return inv;
    }

    @Operation(summary = "Acheter un objet (débite le wallet du joueur)")
    @PostMapping("/purchase")
    @ResponseStatus(HttpStatus.CREATED)
    public InventoryItem purchase(@RequestBody PurchaseRequest req) {
        if (req.getPlayerId() == null) req.setPlayerId(Me.id());   // par défaut : pour soi
        Me.check(req.getPlayerId());
        return service.purchase(req);
    }

    @PutMapping("/{id}/equip")
    public InventoryItem equip(@PathVariable Long id) {
        Me.check(service.findById(id).getPlayerId());
        return service.equip(id);
    }

    @PutMapping("/{id}/unequip")
    public InventoryItem unequip(@PathVariable Long id) {
        Me.check(service.findById(id).getPlayerId());
        return service.unequip(id);
    }

    @Operation(summary = "Rembourser un objet (crédite le wallet du joueur)")
    @DeleteMapping("/{id}/refund")
    public void refund(@PathVariable Long id) {
        Me.check(service.findById(id).getPlayerId());
        service.refund(id);
    }
}

package tn.gaming.store_inventory_service.service;

import feign.FeignException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.gaming.store_inventory_service.client.WalletClient;
import tn.gaming.store_inventory_service.dto.PurchaseRequest;
import tn.gaming.store_inventory_service.entity.InventoryItem;
import tn.gaming.store_inventory_service.entity.StoreItem;
import tn.gaming.store_inventory_service.event.EventPublisher;
import tn.gaming.store_inventory_service.event.InventoryEvent;
import tn.gaming.store_inventory_service.repository.InventoryItemRepository;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class InventoryService {

    private final InventoryItemRepository repo;
    private final StoreItemService storeItemService;
    private final WalletClient walletClient;      // communication synchrone (OpenFeign)
    private final EventPublisher eventPublisher;  // communication asynchrone (RabbitMQ)

    public InventoryService(InventoryItemRepository repo, StoreItemService storeItemService,
                            WalletClient walletClient, EventPublisher eventPublisher) {
        this.repo = repo;
        this.storeItemService = storeItemService;
        this.walletClient = walletClient;
        this.eventPublisher = eventPublisher;
    }

    public List<InventoryItem> findByPlayer(String playerId) {
        return repo.findByPlayerId(playerId);
    }

    /** Objets équipés, visibles par tous (profil du joueur dans Match & Tournoi). */
    public List<StoreItem> equipped(String playerId) {
        return repo.findByPlayerIdAndEquippedTrue(playerId).stream().map(InventoryItem::getStoreItem).toList();
    }

    public InventoryItem findById(Long id) {
        return repo.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Objet d'inventaire introuvable : " + id));
    }

    // Achat : vérifie l'objet, débite le wallet, puis ajoute l'objet à l'inventaire
    @Transactional
    public InventoryItem purchase(PurchaseRequest req) {
        if (req.getPlayerId() == null || req.getStoreItemId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "playerId et storeItemId sont obligatoires");
        }
        StoreItem item = storeItemService.findById(req.getStoreItemId());
        if (!item.isAvailable()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cet objet n'est pas en vente");
        }
        if (repo.existsByPlayerIdAndStoreItemId(req.getPlayerId(), item.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Le joueur possède déjà cet objet");
        }

        try {
            walletClient.debit(req.getPlayerId(), item.getPrice());
        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Wallet introuvable pour le joueur " + req.getPlayerId());
        } catch (FeignException.BadRequest e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Solde insuffisant");
        } catch (FeignException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "wallet-service indisponible");
        }

        InventoryItem inv = new InventoryItem();
        inv.setPlayerId(req.getPlayerId());
        inv.setStoreItem(item);
        inv.setPricePaid(item.getPrice());
        inv.setPurchaseDate(LocalDateTime.now());
        InventoryItem saved;
        try {
            saved = repo.saveAndFlush(inv);
        } catch (RuntimeException e) {
            walletClient.credit(req.getPlayerId(), item.getPrice()); // compensation
            if (e instanceof DataIntegrityViolationException) {      // acheté au même instant par une autre requête
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Le joueur possède déjà cet objet");
            }
            throw e;
        }
        eventPublisher.publish(new InventoryEvent("PURCHASE", saved.getPlayerId(), item.getId(),
                item.getName(), item.getPrice(), LocalDateTime.now().toString()));
        return saved;
    }

    // Équiper un objet : un seul objet équipé par type et par joueur
    @Transactional
    public InventoryItem equip(Long id) {
        InventoryItem inv = findById(id);
        for (InventoryItem other : repo.findByPlayerId(inv.getPlayerId())) {
            if (other.isEquipped() && other.getStoreItem().getType() == inv.getStoreItem().getType()) {
                other.setEquipped(false);
                repo.save(other);
            }
        }
        inv.setEquipped(true);
        return repo.save(inv);
    }

    @Transactional
    public InventoryItem unequip(Long id) {
        InventoryItem inv = findById(id);
        inv.setEquipped(false);
        return repo.save(inv);
    }

    // Remboursement : rend les coins au joueur et retire l'objet
    @Transactional
    public void refund(Long id) {
        InventoryItem inv = findById(id);
        if (repo.remove(id) == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cet objet est déjà remboursé");
        }
        try {
            walletClient.credit(inv.getPlayerId(), inv.getPricePaid());   // en cas d'échec, l'objet reste au joueur (rollback)
        } catch (FeignException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "wallet-service indisponible");
        }
        eventPublisher.publish(new InventoryEvent("REFUND", inv.getPlayerId(), inv.getStoreItem().getId(),
                inv.getStoreItem().getName(), inv.getPricePaid(), LocalDateTime.now().toString()));
    }
}

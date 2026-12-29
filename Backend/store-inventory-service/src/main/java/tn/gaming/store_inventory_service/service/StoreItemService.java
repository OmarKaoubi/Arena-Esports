package tn.gaming.store_inventory_service.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.gaming.store_inventory_service.dto.StoreItemRequest;
import tn.gaming.store_inventory_service.entity.ItemType;
import tn.gaming.store_inventory_service.entity.StoreItem;
import tn.gaming.store_inventory_service.repository.InventoryItemRepository;
import tn.gaming.store_inventory_service.repository.StoreItemImageRepository;
import tn.gaming.store_inventory_service.repository.StoreItemRepository;

import java.util.List;

@Service
public class StoreItemService {

    private final StoreItemRepository repo;
    private final InventoryItemRepository inventory;
    private final StoreItemImageRepository images;

    public StoreItemService(StoreItemRepository repo, InventoryItemRepository inventory, StoreItemImageRepository images) {
        this.repo = repo;
        this.inventory = inventory;
        this.images = images;
    }

    public List<StoreItem> findAll() {
        return repo.findAll();
    }

    public List<StoreItem> findByType(ItemType type) {
        return repo.findByType(type);
    }

    public StoreItem findById(Long id) {
        return repo.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Item introuvable : " + id));
    }

    public StoreItem create(StoreItemRequest request) {
        return repo.save(fill(new StoreItem(), request));
    }

    public StoreItem update(Long id, StoreItemRequest request) {
        return repo.save(fill(findById(id), request));
    }

    @Transactional
    public void delete(Long id) {
        findById(id);          // 404 si l'objet n'existe pas
        if (inventory.existsByStoreItemId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Des joueurs possèdent cet objet : retirez-le plutôt de la vente");
        }
        images.deleteById(id);
        repo.deleteById(id);
    }

    private static StoreItem fill(StoreItem item, StoreItemRequest r) {
        item.setName(r.name());
        item.setDescription(r.description());
        item.setType(r.type());
        item.setPrice(r.price());
        item.setAvailable(r.available() == null || r.available());
        item.setGameId(r.gameId());
        item.setArtworkUrl(r.artworkUrl());
        return item;
    }
}

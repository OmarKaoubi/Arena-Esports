package tn.gaming.store_inventory_service.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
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

    public StoreItem create(StoreItem item) {
        check(item);
        item.setId(null);      // toujours un nouvel objet
        return repo.save(item);
    }

    public StoreItem update(Long id, StoreItem data) {
        check(data);
        StoreItem item = findById(id);
        item.setName(data.getName());
        item.setDescription(data.getDescription());
        item.setType(data.getType());
        item.setPrice(data.getPrice());
        item.setAvailable(data.isAvailable());
        return repo.save(item);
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

    private void check(StoreItem item) {
        if (item.getName() == null || item.getName().isBlank() || item.getType() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le nom et le type sont obligatoires");
        }
        if (item.getPrice() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le prix doit être positif");
        }
    }
}

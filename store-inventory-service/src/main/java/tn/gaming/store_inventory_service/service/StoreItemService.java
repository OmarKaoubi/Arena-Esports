package tn.gaming.store_inventory_service.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tn.gaming.store_inventory_service.entity.ItemType;
import tn.gaming.store_inventory_service.entity.StoreItem;
import tn.gaming.store_inventory_service.repository.StoreItemRepository;

import java.util.List;

@Service
public class StoreItemService {

    private final StoreItemRepository repo;

    public StoreItemService(StoreItemRepository repo) {
        this.repo = repo;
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
        return repo.save(item);
    }

    public StoreItem update(Long id, StoreItem data) {
        StoreItem item = findById(id);
        item.setName(data.getName());
        item.setDescription(data.getDescription());
        item.setType(data.getType());
        item.setPrice(data.getPrice());
        item.setAvailable(data.isAvailable());
        return repo.save(item);
    }

    public void delete(Long id) {
        findById(id);          // 404 si l'objet n'existe pas
        repo.deleteById(id);
    }
}

package tn.gaming.store_inventory_service.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;
import tn.gaming.store_inventory_service.entity.ItemType;
import tn.gaming.store_inventory_service.entity.StoreItem;
import tn.gaming.store_inventory_service.service.StoreItemService;

import java.util.List;

@RestController
@RequestMapping("/api/store/items")
@Tag(name = "Store items", description = "Catalogue du store")
public class StoreItemController {

    private final StoreItemService service;

    public StoreItemController(StoreItemService service) {
        this.service = service;
    }

    // GET /api/store/items   ou   /api/store/items?type=SKIN
    @GetMapping
    public List<StoreItem> getAll(@RequestParam(required = false) ItemType type) {
        return (type == null) ? service.findAll() : service.findByType(type);
    }

    @GetMapping("/{id}")
    public StoreItem getById(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping
    public StoreItem create(@RequestBody StoreItem item) {
        return service.create(item);
    }

    @PutMapping("/{id}")
    public StoreItem update(@PathVariable Long id, @RequestBody StoreItem item) {
        return service.update(id, item);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}

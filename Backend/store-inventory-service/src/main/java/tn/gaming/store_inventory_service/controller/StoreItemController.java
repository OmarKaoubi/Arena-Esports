package tn.gaming.store_inventory_service.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.gaming.store_inventory_service.dto.StoreItemRequest;
import tn.gaming.store_inventory_service.entity.ItemType;
import tn.gaming.store_inventory_service.entity.StoreItem;
import tn.gaming.store_inventory_service.entity.StoreItemImage;
import tn.gaming.store_inventory_service.service.StoreItemImageService;
import tn.gaming.store_inventory_service.service.StoreItemService;

import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.util.List;

@RestController
@RequestMapping("/api/store/items")
@Tag(name = "Store items", description = "Catalogue du store")
public class StoreItemController {

    private final StoreItemService service;
    private final StoreItemImageService images;

    public StoreItemController(StoreItemService service, StoreItemImageService images) {
        this.service = service;
        this.images = images;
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
    @ResponseStatus(HttpStatus.CREATED)
    public StoreItem create(@Valid @RequestBody StoreItemRequest item) {
        return service.create(item);
    }

    @PutMapping("/{id}")
    public StoreItem update(@PathVariable Long id, @Valid @RequestBody StoreItemRequest item) {
        return service.update(id, item);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @Operation(summary = "Photo d'un objet (publique)")
    @GetMapping("/{id}/image")
    public ResponseEntity<byte[]> image(@PathVariable Long id) {
        StoreItemImage image = images.find(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.getContentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePublic())
                .body(image.getData());
    }

    @Operation(summary = "Envoyer ou remplacer la photo : PNG, JPEG ou WebP dans le corps de la requête (ADMIN)")
    @PutMapping("/{id}/image")
    public StoreItem saveImage(@PathVariable Long id, InputStream body) throws IOException {
        // un octet de plus que la limite suffit pour refuser, sans lire tout un fichier énorme
        return images.save(id, body.readNBytes(StoreItemImageService.MAX_BYTES + 1));
    }

    @Operation(summary = "Retirer la photo (ADMIN)")
    @DeleteMapping("/{id}/image")
    public StoreItem deleteImage(@PathVariable Long id) {
        return images.delete(id);
    }
}

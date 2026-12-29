package tn.gaming.store_inventory_service.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.gaming.store_inventory_service.entity.StoreItem;
import tn.gaming.store_inventory_service.entity.StoreItemImage;
import tn.gaming.store_inventory_service.repository.StoreItemImageRepository;
import tn.gaming.store_inventory_service.repository.StoreItemRepository;

import java.nio.charset.StandardCharsets;

@Service
public class StoreItemImageService {

    /**
     * MySQL accepte 1 Mo par requête (max_allowed_packet de XAMPP) et le pilote écrit la photo en hexadécimal, deux fois plus long.
     * Le site réduit la photo avant l'envoi : elle pèse en général moins de 100 Ko.
     */
    public static final int MAX_BYTES = 500 * 1024;

    private final StoreItemRepository items;
    private final StoreItemImageRepository images;

    public StoreItemImageService(StoreItemRepository items, StoreItemImageRepository images) {
        this.items = items;
        this.images = images;
    }

    public StoreItemImage find(Long itemId) {
        return images.findById(itemId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Cet objet n'a pas de photo"));
    }

    @Transactional
    public StoreItem save(Long itemId, byte[] data) {
        StoreItem item = item(itemId);
        if (data.length > MAX_BYTES) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Photo trop lourde (500 Ko maximum)");
        }
        images.save(new StoreItemImage(itemId, contentType(data), data));
        item.setImageVersion(System.currentTimeMillis());
        return items.save(item);
    }

    @Transactional
    public StoreItem delete(Long itemId) {
        StoreItem item = item(itemId);
        images.deleteById(itemId);
        item.setImageVersion(null);
        return items.save(item);
    }

    private StoreItem item(Long id) {
        return items.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Item introuvable : " + id));
    }

    /** Le type vient du contenu, pas de ce qu'annonce le client. Pas de SVG : il peut contenir du code. */
    private static String contentType(byte[] d) {
        String head = new String(d, 0, Math.min(d.length, 12), StandardCharsets.ISO_8859_1);
        if (head.startsWith("\u0089PNG\r\n\u001a\n")) return "image/png";
        if (head.startsWith("\u00ff\u00d8\u00ff")) return "image/jpeg";
        if (head.startsWith("RIFF") && head.endsWith("WEBP")) return "image/webp";
        throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Choisis une photo PNG, JPEG ou WebP");
    }
}

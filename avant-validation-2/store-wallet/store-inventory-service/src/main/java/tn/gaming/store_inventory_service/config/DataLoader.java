package tn.gaming.store_inventory_service.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import tn.gaming.store_inventory_service.entity.ItemType;
import tn.gaming.store_inventory_service.entity.StoreItem;
import tn.gaming.store_inventory_service.repository.StoreItemRepository;
import tn.gaming.store_inventory_service.service.StoreItemImageService;

@Configuration
public class DataLoader {

    @Bean
    CommandLineRunner seedStore(StoreItemRepository repo, StoreItemImageService images) {
        return args -> {
            if (repo.count() > 0) return;
            images.save(repo.save(item("Dragon Skin", "Skin légendaire de dragon", ItemType.SKIN, 500)).getId(), photo("dragon-skin"));
            images.save(repo.save(item("Ninja Skin", "Skin furtif", ItemType.SKIN, 300)).getId(), photo("ninja-skin"));
            images.save(repo.save(item("Champion Badge", "Badge du champion de la saison", ItemType.BADGE, 150)).getId(), photo("champion-badge"));
            images.save(repo.save(item("Victory Dance", "Emote de victoire", ItemType.EMOTE, 100)).getId(), photo("victory-dance"));
            images.save(repo.save(item("Golden Frame", "Cadre d'avatar doré", ItemType.AVATAR_FRAME, 250)).getId(), photo("golden-frame"));
        };
    }

    /** Photos de départ : src/main/resources/images. L'admin peut les remplacer. */
    private static byte[] photo(String name) throws java.io.IOException {
        return new ClassPathResource("images/" + name + ".webp").getContentAsByteArray();
    }

    private StoreItem item(String name, String desc, ItemType type, int price) {
        StoreItem i = new StoreItem();
        i.setName(name);
        i.setDescription(desc);
        i.setType(type);
        i.setPrice(price);
        i.setAvailable(true);
        return i;
    }
}

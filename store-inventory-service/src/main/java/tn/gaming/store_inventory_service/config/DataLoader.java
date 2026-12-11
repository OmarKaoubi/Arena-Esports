package tn.gaming.store_inventory_service.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tn.gaming.store_inventory_service.entity.ItemType;
import tn.gaming.store_inventory_service.entity.StoreItem;
import tn.gaming.store_inventory_service.repository.StoreItemRepository;

@Configuration
public class DataLoader {

    @Bean
    CommandLineRunner seedStore(StoreItemRepository repo) {
        return args -> {
            if (repo.count() > 0) return;
            repo.save(item("Dragon Skin", "Skin légendaire de dragon", ItemType.SKIN, 500));
            repo.save(item("Ninja Skin", "Skin furtif", ItemType.SKIN, 300));
            repo.save(item("Champion Badge", "Badge du champion de la saison", ItemType.BADGE, 150));
            repo.save(item("Victory Dance", "Emote de victoire", ItemType.EMOTE, 100));
            repo.save(item("Golden Frame", "Cadre d'avatar doré", ItemType.AVATAR_FRAME, 250));
        };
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

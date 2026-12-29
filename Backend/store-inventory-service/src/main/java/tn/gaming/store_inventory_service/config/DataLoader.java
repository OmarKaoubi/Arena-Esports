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
            if (repo.count() == 0) seedOwnCosmetics(repo, images);
            if (!repo.existsByGameIdNotNull()) seedCollection(repo);
        };
    }

    /** Cosmétiques créés pour la plateforme. */
    private void seedOwnCosmetics(StoreItemRepository repo, StoreItemImageService images) throws java.io.IOException {
        images.save(repo.save(item("Dragon Skin", "Skin légendaire de dragon", ItemType.SKIN, 500)).getId(), photo("dragon-skin"));
        images.save(repo.save(item("Ninja Skin", "Skin furtif", ItemType.SKIN, 300)).getId(), photo("ninja-skin"));
        images.save(repo.save(item("Champion Badge", "Badge du champion de la saison", ItemType.BADGE, 150)).getId(), photo("champion-badge"));
        images.save(repo.save(item("Victory Dance", "Emote de victoire", ItemType.EMOTE, 100)).getId(), photo("victory-dance"));
        images.save(repo.save(item("Golden Frame", "Cadre d'avatar doré", ItemType.AVATAR_FRAME, 250)).getId(), photo("golden-frame"));
    }

    /**
     * Objets de collection inspirés de cosmétiques officiels : ils décorent le profil NexusPlay et n'ont aucune valeur
     * dans le jeu d'origine. Visuels : voir Documentation/ASSETS.md.
     */
    private void seedCollection(StoreItemRepository repo) {
        repo.saveAll(java.util.List.of(
                collectible("Ahri popstar", ItemType.SKIN, 450, 1, "League of Legends", "league-of-legends/skin-ahri-4"),
                collectible("PROJET : Yasuo", ItemType.SKIN, 500, 1, "League of Legends", "league-of-legends/skin-yasuo-2"),
                collectible("Lux élémentaliste", ItemType.SKIN, 600, 1, "League of Legends", "league-of-legends/skin-lux-7"),
                collectible("Glitchpop · Vandal", ItemType.SKIN, 400, 2, "VALORANT", "valorant/skin-vandal-glitchpop"),
                collectible("Kuronami · Vandal", ItemType.SKIN, 550, 2, "VALORANT", "valorant/skin-vandal-kuronami"),
                collectible("AWP | Dragon Lore", ItemType.SKIN, 900, 3, "Counter-Strike 2", "counter-strike-2/skin-awp-dragon-lore"),
                collectible("AK-47 | Redline", ItemType.SKIN, 250, 3, "Counter-Strike 2", "counter-strike-2/skin-ak-47-redline"),
                collectible("★ Karambit | Doppler", ItemType.SKIN, 800, 3, "Counter-Strike 2", "counter-strike-2/skin-karambit-doppler"),
                collectible("Peely", ItemType.SKIN, 300, 5, "Fortnite", "fortnite/skin-peely"),
                collectible("Midas", ItemType.SKIN, 480, 5, "Fortnite", "fortnite/skin-midas"),
                collectible("Drift", ItemType.SKIN, 350, 5, "Fortnite", "fortnite/skin-drift"),
                collectible("Carte héros : Juggernaut", ItemType.AVATAR_FRAME, 200, 9, "Dota 2", "dota-2/hero-juggernaut")));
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

    private StoreItem collectible(String name, ItemType type, int price, long gameId, String game, String artwork) {
        StoreItem i = item(name, "Objet de collection " + game + ". Décore ton profil NexusPlay, sans valeur dans le jeu officiel.", type, price);
        i.setGameId(gameId);
        i.setArtworkUrl("/games/official/" + artwork + ".webp");
        return i;
    }
}

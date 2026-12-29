package tn.gaming.store_inventory_service.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

@Entity
public class StoreItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private String description;

    @Enumerated(EnumType.STRING)
    private ItemType type;

    private int price;                 // prix en coins
    private boolean available = true;  // en vente ou non

    private Long gameId;              // jeu du catalogue NexusPlay (facultatif)
    private String artworkUrl;        // visuel servi par NexusPlay, en attendant une photo

    @JsonIgnore
    private Long imageVersion;         // date du dernier envoi de la photo, null sans photo

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public ItemType getType() { return type; }
    public void setType(ItemType type) { this.type = type; }
    public int getPrice() { return price; }
    public void setPrice(int price) { this.price = price; }
    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }
    public Long getGameId() { return gameId; }
    public void setGameId(Long gameId) { this.gameId = gameId; }
    public String getArtworkUrl() { return artworkUrl; }
    public void setArtworkUrl(String artworkUrl) { this.artworkUrl = artworkUrl; }
    public void setImageVersion(Long imageVersion) { this.imageVersion = imageVersion; }

    /** Adresse de la photo, sinon le visuel du jeu, sinon null. Elle change à chaque envoi : le navigateur ne garde pas l'ancienne. */
    public String getImageUrl() {
        return imageVersion == null ? artworkUrl : "/api/store/items/" + id + "/image?v=" + imageVersion;
    }
}
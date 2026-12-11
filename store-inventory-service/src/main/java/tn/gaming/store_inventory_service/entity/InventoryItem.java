package tn.gaming.store_inventory_service.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
public class InventoryItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long playerId;   // juste l'id : le joueur est dans un autre service

    @ManyToOne
    @JoinColumn(name = "store_item_id")
    private StoreItem storeItem;

    private int pricePaid;
    private LocalDateTime purchaseDate;
    private boolean equipped = false;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getPlayerId() { return playerId; }
    public void setPlayerId(Long playerId) { this.playerId = playerId; }
    public StoreItem getStoreItem() { return storeItem; }
    public void setStoreItem(StoreItem storeItem) { this.storeItem = storeItem; }
    public int getPricePaid() { return pricePaid; }
    public void setPricePaid(int pricePaid) { this.pricePaid = pricePaid; }
    public LocalDateTime getPurchaseDate() { return purchaseDate; }
    public void setPurchaseDate(LocalDateTime purchaseDate) { this.purchaseDate = purchaseDate; }
    public boolean isEquipped() { return equipped; }
    public void setEquipped(boolean equipped) { this.equipped = equipped; }
}
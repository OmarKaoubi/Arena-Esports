package tn.gaming.store_inventory_service.dto;

public class PurchaseRequest {
    private Long playerId;
    private Long storeItemId;

    public Long getPlayerId() { return playerId; }
    public void setPlayerId(Long playerId) { this.playerId = playerId; }
    public Long getStoreItemId() { return storeItemId; }
    public void setStoreItemId(Long storeItemId) { this.storeItemId = storeItemId; }
}

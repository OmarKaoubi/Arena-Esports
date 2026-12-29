package tn.gaming.store_inventory_service.dto;

public class PurchaseRequest {
    private String playerId;
    private Long storeItemId;

    public String getPlayerId() { return playerId; }
    public void setPlayerId(String playerId) { this.playerId = playerId; }
    public Long getStoreItemId() { return storeItemId; }
    public void setStoreItemId(Long storeItemId) { this.storeItemId = storeItemId; }
}

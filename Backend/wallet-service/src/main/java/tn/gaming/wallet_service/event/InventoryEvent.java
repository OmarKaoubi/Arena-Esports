package tn.gaming.wallet_service.event;

/** Message reçu de store-inventory-service via RabbitMQ (même structure JSON). */
public class InventoryEvent {

    private String type;
    private String playerId;
    private Long storeItemId;
    private String itemName;
    private int amount;
    private String occurredAt;

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getPlayerId() { return playerId; }
    public void setPlayerId(String playerId) { this.playerId = playerId; }
    public Long getStoreItemId() { return storeItemId; }
    public void setStoreItemId(Long storeItemId) { this.storeItemId = storeItemId; }
    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }
    public int getAmount() { return amount; }
    public void setAmount(int amount) { this.amount = amount; }
    public String getOccurredAt() { return occurredAt; }
    public void setOccurredAt(String occurredAt) { this.occurredAt = occurredAt; }
}

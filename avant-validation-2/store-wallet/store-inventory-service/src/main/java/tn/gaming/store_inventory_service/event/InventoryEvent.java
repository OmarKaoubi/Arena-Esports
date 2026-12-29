package tn.gaming.store_inventory_service.event;

/**
 * Message envoyé dans RabbitMQ après un achat ou un remboursement.
 * Il est lu (plus tard, de façon asynchrone) par wallet-service qui l'ajoute à l'historique.
 */
public class InventoryEvent {

    private String type;            // PURCHASE ou REFUND
    private String playerId;
    private Long storeItemId;
    private String itemName;
    private int amount;             // coins débités (achat) ou rendus (remboursement)
    private String occurredAt;      // date ISO-8601

    public InventoryEvent() { }

    public InventoryEvent(String type, String playerId, Long storeItemId, String itemName, int amount, String occurredAt) {
        this.type = type;
        this.playerId = playerId;
        this.storeItemId = storeItemId;
        this.itemName = itemName;
        this.amount = amount;
        this.occurredAt = occurredAt;
    }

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

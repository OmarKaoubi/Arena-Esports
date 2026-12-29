package tn.gaming.wallet_service.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** Ligne de l'historique d'un wallet, créée à partir des événements RabbitMQ. */
@Entity
@Table(name = "wallet_transaction")
public class WalletTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 64)
    private String playerId;
    private String type;        // PURCHASE (débit), REFUND, WELCOME, MATCH_WIN, ADMIN_CREDIT (crédits), COACHING_COMPLETED (pour information)
    private Long storeItemId;
    private String itemName;
    private int amount;
    private LocalDateTime occurredAt;   // moment de l'achat dans store-inventory-service
    /** Origine unique (ex. "match:12") : un événement livré deux fois n'est compté qu'une fois. */
    @Column(unique = true, length = 100)
    private String reference;
    private LocalDateTime receivedAt;   // moment où wallet-service a lu le message

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getPlayerId() { return playerId; }
    public void setPlayerId(String playerId) { this.playerId = playerId; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public Long getStoreItemId() { return storeItemId; }
    public void setStoreItemId(Long storeItemId) { this.storeItemId = storeItemId; }
    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }
    public int getAmount() { return amount; }
    public void setAmount(int amount) { this.amount = amount; }
    public LocalDateTime getOccurredAt() { return occurredAt; }
    public void setOccurredAt(LocalDateTime occurredAt) { this.occurredAt = occurredAt; }
    public String getReference() { return reference; }
    public void setReference(String reference) { this.reference = reference; }
    public LocalDateTime getReceivedAt() { return receivedAt; }
    public void setReceivedAt(LocalDateTime receivedAt) { this.receivedAt = receivedAt; }
}

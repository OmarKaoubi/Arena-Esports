package tn.gaming.store_inventory_service.dto;

public class WalletDto {
    private Long id;
    private String playerId;
    private int balance;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getPlayerId() { return playerId; }
    public void setPlayerId(String playerId) { this.playerId = playerId; }
    public int getBalance() { return balance; }
    public void setBalance(int balance) { this.balance = balance; }
}

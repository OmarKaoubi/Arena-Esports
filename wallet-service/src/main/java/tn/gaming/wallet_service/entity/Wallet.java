package tn.gaming.wallet_service.entity;

import jakarta.persistence.*;

@Entity
public class Wallet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long playerId;   // le joueur à qui appartient ce portefeuille
    private int balance;     // nombre de coins

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getPlayerId() { return playerId; }
    public void setPlayerId(Long playerId) { this.playerId = playerId; }
    public int getBalance() { return balance; }
    public void setBalance(int balance) { this.balance = balance; }
}

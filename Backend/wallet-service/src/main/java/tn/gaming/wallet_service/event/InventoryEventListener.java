package tn.gaming.wallet_service.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.gaming.wallet_service.config.RabbitConfig;
import tn.gaming.wallet_service.entity.WalletTransaction;
import tn.gaming.wallet_service.repository.WalletTransactionRepository;

import java.time.LocalDateTime;

/**
 * Communication ASYNCHRONE : wallet-service écoute la file RabbitMQ et enregistre
 * chaque achat / remboursement dans l'historique, sans que store-inventory-service attende.
 */
@Component
public class InventoryEventListener {

    private static final Logger log = LoggerFactory.getLogger(InventoryEventListener.class);
    private final WalletTransactionRepository repo;

    public InventoryEventListener(WalletTransactionRepository repo) {
        this.repo = repo;
    }

    @RabbitListener(queues = RabbitConfig.QUEUE)
    public void onInventoryEvent(InventoryEvent event) {
        log.info("Événement reçu [{}] joueur={} objet={} montant={}",
                event.getType(), event.getPlayerId(), event.getItemName(), event.getAmount());
        WalletTransaction t = new WalletTransaction();
        t.setPlayerId(event.getPlayerId());
        t.setType(event.getType());
        t.setStoreItemId(event.getStoreItemId());
        t.setItemName(event.getItemName());
        t.setAmount(event.getAmount());
        t.setOccurredAt(event.getOccurredAt() != null ? LocalDateTime.parse(event.getOccurredAt()) : LocalDateTime.now());
        t.setReceivedAt(LocalDateTime.now());
        repo.save(t);
    }
}

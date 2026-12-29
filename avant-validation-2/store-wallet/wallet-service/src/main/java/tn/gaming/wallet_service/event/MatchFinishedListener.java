package tn.gaming.wallet_service.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tn.gaming.wallet_service.config.RabbitConfig;
import tn.gaming.wallet_service.service.WalletService;

/** Le vainqueur d'un match (Match & Tournoi) gagne des coins, une seule fois par match. */
@Component
public class MatchFinishedListener {

    private static final Logger log = LoggerFactory.getLogger(MatchFinishedListener.class);

    private final WalletService wallets;
    private final int coins;

    public MatchFinishedListener(WalletService wallets, @Value("${wallet.match-win-coins:50}") int coins) {
        this.wallets = wallets;
        this.coins = coins;
    }

    @RabbitListener(queues = RabbitConfig.MATCH_QUEUE)
    public void onMatchFinished(MatchFinishedEvent event) {
        if (coins <= 0 || event.winnerId() == null) return;
        boolean paid = wallets.reward(event.winnerId(), coins, "MATCH_WIN", "Victoire contre " + event.loserName(), "match:" + event.matchId());
        log.info("match.finished n°{} : {}", event.matchId(), paid ? coins + " coins au vainqueur" : "déjà récompensé");
    }
}

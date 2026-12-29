package tn.gaming.wallet_service.event;

/** Champs utiles ici de l'événement « match.finished » publié par Match & Tournoi. */
public record MatchFinishedEvent(Long matchId, String winnerId, String firstPlayerId, String firstPlayerName, String secondPlayerName) {

    String loserName() {
        return winnerId.equals(firstPlayerId) ? secondPlayerName : firstPlayerName;
    }
}

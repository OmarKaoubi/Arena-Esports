package com.esport.match_tournament_service.notification;

public enum NotificationType {
    /** Le tournoi commence dans moins de 24 h. */
    TOURNAMENT_STARTS_TOMORROW,
    /** Le tournoi commence dans moins d'une heure. */
    TOURNAMENT_STARTS_SOON,
    /** Un participant d'un de mes tournois a lancé un direct (microservice Stream). */
    STREAM_STARTED
}

package com.esport.match_tournament_service.notification;

public enum NotificationType {
    /** Le tournoi commence dans moins de 24 h. */
    TOURNAMENT_STARTS_TOMORROW,
    /** Le tournoi commence dans moins d'une heure. */
    TOURNAMENT_STARTS_SOON,
    /** Un participant d'un de mes tournois a lancé un direct (microservice Stream). */
    STREAM_STARTED,
    /** Au coach : un joueur a réservé une séance (microservice Coaching). */
    COACHING_BOOKED,
    /** Au joueur : le coach a confirmé la séance. */
    COACHING_CONFIRMED,
    /** Au joueur : la séance est terminée, il peut laisser un avis. */
    COACHING_COMPLETED,
    /** Au joueur : sa séance est annulée (par le coach, ou paiement refusé). */
    COACHING_CANCELLED,
    /** Au coach : le joueur a annulé la séance. */
    COACHING_CANCELLED_BY_PLAYER,
    /** Au recruteur : un joueur a postulé à son offre (microservice Recrutement). */
    APPLICATION_RECEIVED,
    /** Au joueur : sa candidature est acceptée. */
    APPLICATION_ACCEPTED
}

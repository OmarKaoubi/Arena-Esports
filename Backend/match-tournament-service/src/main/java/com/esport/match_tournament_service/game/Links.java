package com.esport.match_tournament_service.game;

/** Adresses acceptées : images du site, ou pages en https. Jamais « javascript: » ni http. */
final class Links {

    static final String IMAGE = "/games/[\\w./-]+|https://\\S+";
    static final String IMAGE_MESSAGE = "doit commencer par /games/ ou https://";
    static final String WEB = "https://\\S+";
    static final String WEB_MESSAGE = "doit commencer par https://";

    private Links() {
    }
}

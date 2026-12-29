#!/usr/bin/env python3
"""Remplit le site Recrutement (http://localhost:4600) : offres et candidatures de la communauté tunisienne.

Prérequis : plateforme démarrée (start-all.ps1) et comptes créés par seed_tunisia.py. Tout passe par l'API, avec les vrais
comptes de démonstration : ELO minimum, droits et notifications s'appliquent. Peut être relancé : une offre déjà présente est ignorée.

    python scripts/seed_recruitment.py
"""
import datetime
import sys

from seed_tunisia import GW, http, kc_token

if hasattr(sys.stdout, "reconfigure"):
    sys.stdout.reconfigure(encoding="utf-8")

# (auteur, organisation, jeu, titre, rôle, ELO min, région, jours avant la date limite, nom du tournoi, description, fermée ?)
OFFERS = [
    ("recruiter", 1, 1, "Support pour l'équipe principale", "Support", 1000, "Afrique", 11, "Medina Masters",
     "Tunis. Entraînement quatre soirs par semaine, premier objectif : le Medina Masters.", False),
    ("recruiter", 1, 1, "Capitaine pour l'équipe académie", "Capitaine", 1010, "Afrique", 25, None,
     "Encadrer cinq jeunes joueurs, préparer les matchs et mener les revues de parties.", False),
    ("recruiter", 1, 2, "Joueur d'entrée, équipe de Sousse", "Entrée", 1000, "Afrique", 20, None,
     "Profil agressif, bonne communication. Essai de deux semaines avec l'équipe.", False),
    ("recruiter", 3, 3, "Sniper titulaire", "Sniper", 1000, "Europe", 30, None,
     "Équipe mixte Tunisie et Europe, matchs en ligne le soir. Anglais de base demandé.", False),
    ("recruiter", 3, 4, "Remplaçant pour la saison de printemps", "Polyvalent", 0, "Afrique", 40, None,
     "Disponible le week-end. Idéal pour découvrir la compétition.", False),
    ("recruiter", 1, 4, "Joueur offensif, tournoi de décembre", "Attaque", 0, "Afrique", 15, None,
     "Poste pourvu : merci à tous pour vos candidatures.", True),
    ("organizer", 2, 1, "Jungle pour l'équipe de Sfax", "Jungle", 990, "Afrique", 18, "Medina Masters",
     "Salle d'entraînement à Sfax, matériel fourni. Déplacements pris en charge.", False),
    ("organizer", 2, 2, "Équipe féminine : deux places", "Polyvalent", 0, "Afrique", 35, None,
     "Création d'une équipe féminine. Tous les niveaux sont les bienvenus, coaching prévu.", False),
    ("organizer", 2, 3, "Meneur de jeu, équipe de Bizerte", "Meneur", 1020, "Afrique", 22, None,
     "Appeler les stratégies et garder l'équipe calme dans les fins de match.", False),
    ("organizer", 2, 4, "Défenseur, équipe de Monastir", "Défense", 1000, "Afrique", 28, None,
     "Équipe déjà en place, il manque un défenseur régulier pour les tournois du printemps.", False),
]

MESSAGES = [
    "Disponible tous les soirs après 19 h, je cherche une équipe sérieuse.",
    "Je joue à ce poste depuis trois ans, j'aimerais passer un essai.",
    "J'habite tout près, je peux venir m'entraîner sur place.",
    "Motivation au maximum ! Mes derniers tournois sont sur mon profil.",
    "J'ai déjà joué en équipe et je connais bien ce rôle.",
    None,
]

WOMEN = ["sarra.bensalah", "rim.abidi", "ons.baccouche", "emna.boughanmi", "eya.chebbi", "lina.zayani"]


def api(method, path, token=None, body=None, expected=(200, 201)):
    status, data, _ = http(method, GW + path, body, token)
    if status not in expected:
        raise SystemExit(f"{method} {path} : {status} {data}")
    return data


def main():
    tokens = {}

    def token(user):
        if user not in tokens:
            tokens[user] = kc_token(user, user)
        return tokens[user]

    # Seulement les comptes de démonstration (prenom.nom) : jamais ceux de vraies personnes.
    usernames = {p["id"]: p["username"] for p in players() if "." in p["username"]}
    tournaments = {t["name"]: t["id"] for t in listing(api("GET", "/api/tournaments?size=100"))}
    existing = {o["title"] for o in api("GET", "/api/openings")}
    used = {}
    for n, (owner, org, game, title, role, elo, region, days, tournament, text, closed) in enumerate(OFFERS):
        if title in existing:
            print("déjà là  :", title)
            continue
        offer = api("POST", "/api/openings", token(owner), {
            "organizationId": org, "gameId": game, "tournamentId": tournaments.get(tournament), "title": title,
            "description": text, "requiredRole": role, "minElo": elo, "region": region,
            "deadline": str(datetime.date.today() + datetime.timedelta(days=days))})
        if "féminine" in title:
            candidates = WOMEN[:4]
        else:
            ranking = listing(api("GET", f"/api/ratings?gameId={game}&size=100"))
            candidates = [usernames[r["playerId"]] for r in ranking if r["elo"] >= elo and r["playerId"] in usernames]
            candidates.sort(key=lambda u: used.get(u, 0))  # varier les joueurs d'une offre à l'autre
            candidates = candidates[:2 + n % 3]
        sent = []
        for i, user in enumerate(candidates):
            used[user] = used.get(user, 0) + 1
            sent.append(api("POST", "/api/applications", token(user),
                            {"openingId": offer["id"], "message": MESSAGES[(n + i) % len(MESSAGES)]})["id"])
        # Une offre sur trois environ a déjà une réponse ; le reste attend le recruteur.
        if closed or n % 4 == 0:
            api("PUT", f"/api/applications/{sent[0]}/accept", token(owner))
        if n % 3 == 1 and len(sent) > 1:
            api("PUT", f"/api/applications/{sent[-1]}/reject", token(owner))
        if closed:  # poste pourvu : plus personne en attente
            for application in sent[1:]:
                api("PUT", f"/api/applications/{application}/reject", token(owner))
            api("PUT", f"/api/openings/{offer['id']}/close", token(owner))
        print(f"créée    : {title} ({len(sent)} candidatures)")


def listing(data):
    return data["content"] if isinstance(data, dict) and "content" in data else data


def players():
    return listing(api("GET", "/api/players?size=200"))


if __name__ == "__main__":
    main()

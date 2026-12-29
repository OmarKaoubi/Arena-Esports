#!/usr/bin/env python3
"""Données de démonstration : une communauté esport tunisienne fictive sur dix jeux réels.

Lancé une fois par docker-compose.yml (conteneur "demo-data"). Tout passe par la gateway, avec les comptes du realm
Keycloak (mot de passe = nom d'utilisateur) : règles métier, droits, événements RabbitMQ et calcul de l'ELO s'appliquent.
Les dates sont calculées à partir d'aujourd'hui. Peut être relancé : ce qui existe déjà est ignoré.

À la main :  python Backend/scripts/demo_data.py      (Python 3, aucune dépendance)
"""
import datetime as dt
import json
import os
import random
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
from concurrent.futures import ThreadPoolExecutor

KC = os.environ.get("KC", "http://localhost:8180")
GW = os.environ.get("GW", "http://localhost:8090")
ADMIN_NAME = os.environ.get("ADMIN_DISPLAY_NAME", "Admin NexusPlay")
NOW = dt.datetime.now().replace(microsecond=0)
random.seed(216)   # indicatif téléphonique de la Tunisie : résultat reproductible

LOL, VAL, CS2, RL, FN, COD, GTA, FC, DOTA, R6 = range(1, 11)


# ------------------------------------------------------------------------------------------------ HTTP
def http(method, url, body=None, token=None, form=False):
    data, headers = None, {}
    if body is not None:
        data = urllib.parse.urlencode(body).encode() if form else json.dumps(body).encode()
        headers["Content-Type"] = "application/x-www-form-urlencoded" if form else "application/json"
    elif method != "GET":
        data = b""
    if token:
        headers["Authorization"] = "Bearer " + token
    try:
        with urllib.request.urlopen(urllib.request.Request(url, data, headers, method=method), timeout=40) as r:
            raw = r.read().decode()
            return r.status, json.loads(raw) if raw else None
    except urllib.error.HTTPError as e:
        raw = e.read().decode()
        try:
            return e.code, json.loads(raw)
        except ValueError:
            return e.code, raw


_tokens = {}


def token(user):
    value, at = _tokens.get(user, (None, 0))
    if time.time() - at > 600:       # un jeton vit 15 minutes
        status, b = http("POST", f"{KC}/realms/esport/protocol/openid-connect/token", {
            "grant_type": "password", "client_id": "esport-web", "username": user, "password": user}, form=True)
        if status != 200:
            raise SystemExit(f"Connexion impossible pour {user} : {status}")
        value = b["access_token"]
        _tokens[user] = (value, time.time())
    return value


def api(method, path, user=None, body=None, accept=()):
    """Appel par la gateway. Un service encore en cours d'inscription dans Eureka répond 503 : on insiste un peu."""
    for attempt in range(12):
        status, b = http(method, GW + path, body, token(user) if user else None)
        if status < 400 or status in accept:
            return b
        if status not in (502, 503, 504):
            break
        time.sleep(3)
    raise SystemExit(f"{method} {path} ({user or 'visiteur'}) : {status} {b}")


def listing(b):
    return b["content"] if isinstance(b, dict) and "content" in b else b


def each(fn, items, workers=6):
    with ThreadPoolExecutor(workers) as pool:
        return list(pool.map(fn, items))


# ------------------------------------------------------------------------------------------------ population
PLAYERS = [   # prénom, nom, ville, jeu principal
    ("Mohamed", "Trabelsi", "Tunis", LOL), ("Ahmed", "Ben Ali", "Sfax", VAL), ("Youssef", "Gharbi", "Sousse", FN),
    ("Amine", "Jebali", "Bizerte", COD), ("Walid", "Mejri", "Monastir", GTA), ("Oussama", "Hammami", "Nabeul", CS2),
    ("Aymen", "Chaabane", "Gabès", FC), ("Hamza", "Bouazizi", "Kairouan", RL), ("Bilel", "Ferchichi", "Djerba", DOTA),
    ("Slim", "Mansouri", "Hammamet", R6), ("Firas", "Dridi", "Gafsa", LOL), ("Marwen", "Saidi", "Tozeur", VAL),
    ("Anis", "Karray", "Mahdia", FN), ("Skander", "Haddad", "Tunis", COD), ("Ghassen", "Belhaj", "Sfax", GTA),
    ("Rached", "Zouari", "Sousse", CS2), ("Nizar", "Cherif", "Ariana", FC), ("Wassim", "Ayari", "Ben Arous", RL),
    ("Khalil", "Maaloul", "Tabarka", DOTA), ("Ilyes", "Messaoudi", "Béja", R6), ("Sofiane", "Tlili", "Jendouba", LOL),
    ("Yassine", "Amri", "Kasserine", VAL), ("Hichem", "Rebai", "Médenine", FN), ("Zied", "Khelifi", "Zarzis", COD),
    ("Mehdi", "Ouertani", "La Marsa", GTA), ("Fedi", "Nasri", "Carthage", FC), ("Rami", "Bejaoui", "Sidi Bou Saïd", LOL),
    ("Sarra", "Ben Salah", "Tunis", VAL), ("Yosra", "Gharbi", "Sfax", LOL), ("Ines", "Bouslama", "Sousse", FN),
    ("Nour", "Hamdi", "Monastir", VAL), ("Mariem", "Jlassi", "Bizerte", LOL), ("Rim", "Abidi", "Nabeul", CS2),
    ("Hela", "Kammoun", "Mahdia", FC), ("Emna", "Boughanmi", "Kairouan", VAL), ("Amal", "Sassi", "Gabès", FN),
    ("Cyrine", "Mabrouk", "Hammamet", LOL), ("Ons", "Baccouche", "La Marsa", R6), ("Syrine", "Ben Youssef", "Ariana", COD),
    ("Farah", "Lahmar", "Djerba", FN), ("Rahma", "Belaïd", "Tozeur", GTA), ("Molka", "Dhouib", "Gafsa", RL),
    ("Ghada", "Ennaceur", "Sfax", VAL), ("Wided", "Khemiri", "Tunis", DOTA), ("Maram", "Oueslati", "Sousse", LOL),
    ("Aya", "Triki", "Carthage", FC), ("Lina", "Zayani", "Tabarka", VAL), ("Eya", "Chebbi", "Béja", CS2),
    ("Khouloud", "Nciri", "Monastir", FN), ("Takwa", "Bouzid", "Nabeul", COD),
]
ORGANIZERS = [("Karim", "Jebali", "Tunis"), ("Sonia", "Mansouri", "Sousse"), ("Hatem", "Ben Rejeb", "Sfax"), ("Dorra", "Bouazizi", "Monastir")]
ADMINS = [("Slim", "Ferchichi", "Tunis"), ("Nadia", "Hammami", "La Marsa")]
TEAM = [   # comptes de démonstration du realm
    ("admin", ADMIN_NAME, "Administration de la plateforme NexusPlay."),
    ("organizer", "Leïla Gharsalli", "Organise les compétitions NexusPlay. Une question sur un tournoi ? Écris-moi."),
    ("player", "Yacine Bouraoui", "Mid laner à Tunis, je joue surtout Ahri et Yasuo. Objectif : passer Or cette saison."),
    ("coach", "Anis Khelifi", "Coach League of Legends et VALORANT à Sousse. Dix ans de compétition, cinq de coaching."),
    ("recruiter", "Salma Trabelsi", "Recrute pour Carthage Eagles et Medina Esports."),
    ("elyes.mabrouk", "Elyes Mabrouk", "Coach FPS à Sfax : Call of Duty, Counter-Strike 2 et Rainbow Six Siege."),
    ("olfa.zribi", "Olfa Zribi", "Coach Fortnite et Rocket League à Monastir. Je travaille aussi la gestion du stress."),
    ("tarek.louati", "Tarek Louati", "Responsable du recrutement de Sahel Gaming."),
]
BIOS = {
    LOL: ["Jungler à {c}, main Lee Sin. J'aime contrôler la rivière et les dragons.", "Mid laner de {c}. Ahri quand ça compte, Yasuo quand ça va bien.",
          "Support à {c} : Thresh, une balise de vision toujours en poche."],
    VAL: ["Duelliste à {c}, Jett et le Vandal.", "Contrôleur à {c} : Omen, des fumigènes au bon moment.", "Sentinelle de {c}, main Sage. Le calme gagne des rounds."],
    CS2: ["AWPer à {c}, Mirage est ma carte.", "Entrée de site à {c}. AK-47, pré-visée et beaucoup d'entraînement."],
    RL: ["Joueur Rocket League à {c}. Je travaille mes aériens tous les soirs."],
    FN: ["Joueur Fortnite à {c}, mode sans construction.", "Fortnite duo à {c}. Bonne rotation, bon placement, top 5."],
    COD: ["Call of Duty à {c}, spécialiste Recherche et destruction.", "Slayer à {c}, je joue les points stratégiques."],
    GTA: ["Pilote GTA Online à {c}, courses et contre-la-montre.", "Courses GTA V à {c}. Une trajectoire propre bat la vitesse."],
    FC: ["Joueur EA SPORTS FC à {c}, possession et contre-attaque.", "FC 26 à {c}. Je défends à la main."],
    DOTA: ["Joueur Dota 2 à {c}, position 1, main Juggernaut."],
    R6: ["Rainbow Six Siege à {c}, je tiens les sites en défense."],
}

# nom, jeu, état, places, inscrits, jours par rapport à aujourd'hui, heure
TOURNAMENTS = [
    ("Carthage Cup", LOL, "FINISHED", 16, 16, -45, 18), ("Coupe de Tunis", VAL, "FINISHED", 16, 16, -38, 17),
    ("Sfax Showdown", COD, "FINISHED", 8, 8, -33, 19), ("Djerba Masters", CS2, "FINISHED", 8, 8, -27, 18),
    ("Hammamet Beach Royale", FN, "FINISHED", 16, 16, -21, 20), ("Sousse Open", FC, "FINISHED", 16, 16, -16, 17),
    ("Bizerte Clash", RL, "FINISHED", 8, 8, -12, 20), ("Kairouan Street Racing", GTA, "FINISHED", 8, 8, -8, 21),
    ("Ligue du Sahel", LOL, "IN_PROGRESS", 16, 16, -2, 19), ("Monastir Championship", VAL, "IN_PROGRESS", 16, 16, -1, 17),
    ("Nabeul Arena", COD, "IN_PROGRESS", 8, 8, -1, 19), ("Gabès Gaming Night", FN, "IN_PROGRESS", 8, 8, 0, 9),
    ("Médenine Siege", R6, "IN_PROGRESS", 8, 8, -1, 20),
    ("Coupe express de l'Ariana", LOL, "OPEN", 8, 7, 1, 18), ("Tozeur Oasis Open", LOL, "OPEN", 16, 12, 4, 18),
    ("Gafsa Rising Stars", VAL, "OPEN", 16, 11, 5, 17), ("Carthage Derby", FC, "OPEN", 16, 9, 6, 20),
    ("Medina Masters", FN, "OPEN", 32, 21, 8, 16), ("Tabarka Grand Prix", GTA, "OPEN", 16, 6, 10, 21),
    ("La Marsa Strike", COD, "OPEN", 16, 10, 12, 19), ("Zarzis Ancients", DOTA, "OPEN", 16, 5, 14, 18),
    ("Béja Tactics", CS2, "OPEN", 16, 8, 17, 18),
    ("Coupe de l'Indépendance", VAL, "DRAFT", 16, 0, 60, 18), ("Festival Sidi Bou Saïd", RL, "DRAFT", 8, 0, 75, 18),
]

# coach, jeu, titre, description, niveau, prix (€), minutes
OFFERS = [
    ("coach", LOL, "Prendre l'avantage dans sa voie", "Gestion des vagues de sbires, échanges et premiers retours à la base. On relit une de tes parties.", "BEGINNER", 20, 60),
    ("coach", LOL, "Vision et objectifs : penser la carte", "Où poser ses balises, quand jouer le dragon ou le baron, comment transformer une prise en victoire.", "INTERMEDIATE", 30, 60),
    ("coach", VAL, "Placement du viseur et exécution de site", "Pré-visée, économie d'utilitaires et entrée sur un site à cinq.", "INTERMEDIATE", 30, 75),
    ("elyes.mabrouk", COD, "Points stratégiques : gagner les rotations", "Lire les réapparitions, arriver avant l'adversaire et tenir la zone.", "INTERMEDIATE", 25, 60),
    ("elyes.mabrouk", CS2, "Contrôle du recul et tir au jugé", "Routine d'entraînement de vingt minutes, puis application sur Mirage et Inferno.", "BEGINNER", 18, 60),
    ("elyes.mabrouk", R6, "Défendre un site : renforts et informations", "Préparer un site, répartir les rôles et réagir aux drones.", "ADVANCED", 40, 90),
    ("olfa.zribi", FN, "Rotations et fin de partie", "Choisir sa zone d'atterrissage, garder ses soins et bouger avec la tempête.", "BEGINNER", 15, 45),
    ("olfa.zribi", RL, "Les aériens, pas à pas", "Du premier saut rapide au tir aérien contrôlé, avec un programme de cartes d'entraînement.", "INTERMEDIATE", 25, 60),
]
REVIEWS = [
    (5, "Très clair. J'ai compris pourquoi je perdais mes vagues, et ça se voit dans mes parties."),
    (4, "Bon coach, exemples concrets. J'aurais aimé dix minutes de plus sur la relecture."),
    (5, "Séance au top, repartie avec un vrai programme d'entraînement."),
    (5, "Patient et précis. Je recommande."),
    (4, "Des conseils utiles dès le match suivant."),
]
NOTES = [
    ("Bonne lecture du jeu, bonne communication.", "Regarder la carte toutes les cinq secondes.", "Tenir une partie entière sans mourir avant dix minutes."),
    ("Très bon placement du viseur.", "Garder un utilitaire pour la fin du round.", "Passer de 45 à 50 % de duels gagnés."),
]

# auteur, organisation, jeu, titre, rôle, ELO min, région, jours, tournoi, description, poste pourvu ?
OPENINGS = [
    ("recruiter", 1, LOL, "Support pour l'équipe principale", "Support", 1000, "Afrique", 21, "Tozeur Oasis Open", "Tunis. Entraînement quatre soirs par semaine, premier objectif : le Tozeur Oasis Open.", False),
    ("recruiter", 1, LOL, "Capitaine pour l'équipe académie", "Jungle", 1010, "Afrique", 35, None, "Encadrer cinq jeunes joueurs, préparer les matchs et mener les relectures de parties.", False),
    ("recruiter", 1, VAL, "Duelliste, équipe principale", "Duelliste", 1000, "Afrique", 28, "Gafsa Rising Stars", "Profil agressif, bonne communication. Essai de deux semaines avec l'équipe.", False),
    ("recruiter", 3, CS2, "AWPer titulaire", "AWPer", 1000, "Europe", 30, None, "Équipe Tunisie et Europe, matchs en ligne le soir. Anglais de base demandé.", False),
    ("recruiter", 3, RL, "Remplaçant pour la saison de printemps", "Polyvalent", 0, "Afrique", 45, None, "Disponible le week-end. Idéal pour découvrir la compétition.", False),
    ("recruiter", 3, FN, "Partenaire de duo Fortnite", "Polyvalent", 0, "Afrique", 20, None, "Poste pourvu : merci à tous pour vos candidatures.", True),
    ("tarek.louati", 2, COD, "Slayer pour l'équipe de Sousse", "Slayer", 1000, "Afrique", 25, "La Marsa Strike", "Salle d'entraînement à Sousse, matériel fourni, déplacements pris en charge.", False),
    ("tarek.louati", 2, VAL, "Équipe féminine VALORANT : deux places", "Polyvalent", 0, "Afrique", 40, None, "Création d'une équipe féminine. Tous les niveaux sont les bienvenus, coaching prévu.", False),
    ("tarek.louati", 2, FC, "Joueur EA SPORTS FC 1 contre 1", "Titulaire", 1010, "Afrique", 26, "Carthage Derby", "Représenter Sahel Gaming en compétition individuelle.", False),
    ("tarek.louati", 2, R6, "Défenseur Rainbow Six Siege", "Ancre", 0, "Afrique", 33, None, "Équipe déjà en place, il manque un défenseur régulier.", False),
]
MESSAGES = [
    "Disponible tous les soirs après 19 h, je cherche une équipe sérieuse.",
    "Je joue à ce poste depuis trois ans, j'aimerais passer un essai.",
    "J'habite tout près, je peux venir m'entraîner sur place.",
    "Motivation au maximum. Mes derniers tournois sont sur mon profil.",
    "J'ai déjà joué en équipe et je connais bien ce rôle.",
]
WOMEN = ["sarra.bensalah", "nour.hamdi", "emna.boughanmi", "ghada.ennaceur"]


def username(first, last):
    table = str.maketrans("àâäéèêëîïôöùûüçÀÉÈ", "aaaeeeeiioouuucAEE")
    return f"{first}.{last}".translate(table).lower().replace(" ", "")


# ------------------------------------------------------------------------------------------------ étapes
def seed_profiles():
    people = [(username(f, l), f"{f} {l}", random.choice(BIOS[g]).format(c=c)) for f, l, c, g in PLAYERS]
    people += [(username(f, l), f"{f} {l}", f"Organisation de tournois à {c}. Contacte-moi pour inscrire ton équipe.") for f, l, c in ORGANIZERS]
    people += [(username(f, l), f"{f} {l}", f"Administration NexusPlay ({c}).") for f, l, c in ADMINS]
    people += TEAM

    def profile(person):
        user, name, bio = person
        me = api("GET", "/api/me", user)       # première visite : le profil est créé
        api("PUT", "/api/me", user, {"displayName": name, "bio": bio})
        return user, me["id"]
    ids = dict(each(profile, people))
    print(f"Profils : {len(ids)}")
    return ids


def matches(tid, rnd):
    found = listing(api("GET", f"/api/matches?tournamentId={tid}&size=100"))
    return sorted((m for m in found if m["round"] == rnd and m["status"] == "SCHEDULED"), key=lambda m: m["id"])


def play(tid, rnd, organizer, skill, keep=0):
    """Joue un tour. keep : nombre de matchs laissés, le premier en direct et les autres planifiés."""
    todo = matches(tid, rnd)
    for i, m in enumerate(todo):
        left = len(todo) - i
        if left < keep:
            break
        api("PUT", f"/api/matches/{m['id']}/start", organizer)
        if left == keep:
            continue
        # le meilleur joueur gagne le plus souvent : les classements ont du sens
        a, b = skill.setdefault(m["firstPlayerId"], random.random()), skill.setdefault(m["secondPlayerId"], random.random())
        first = random.random() < 0.5 + (a - b) * 0.8
        lost = random.choice([0, 1, 1, 2])
        score = (3, lost) if first else (lost, 3)
        api("PUT", f"/api/matches/{m['id']}/finish", organizer, {"firstPlayerScore": score[0], "secondPlayerScore": score[1]})


def seed_tournaments(ids):
    existing = {t["name"]: t["id"] for t in listing(api("GET", "/api/tournaments?size=100"))}
    mains = {}
    for f, l, _, g in PLAYERS:
        mains.setdefault(g, []).append(username(f, l))
    everyone = [username(f, l) for f, l, *_ in PLAYERS + ORGANIZERS]
    organizers = ["organizer"] + [username(f, l) for f, l, _ in ORGANIZERS]
    skill = {ids["player"]: 0.72}

    plan = []
    for n, (name, game, state, places, count, day, hour) in enumerate(TOURNAMENTS):
        if name in existing:
            continue
        # d'abord les joueurs dont c'est le jeu principal ; le compte "player" suit League of Legends et VALORANT
        own = mains[game][:]
        others = [u for u in everyone if u not in own]
        random.shuffle(own)
        random.shuffle(others)
        entrants = (own + others)[:count]
        if state in ("FINISHED", "IN_PROGRESS") and game in (LOL, VAL):
            entrants[-1] = "player"
        random.shuffle(entrants)
        plan.append((organizers[n % len(organizers)], name, game, state, places, entrants, day, hour))

    for organizer, name, game, state, places, entrants, day, hour in plan:
        start = (NOW + dt.timedelta(days=day)).replace(hour=hour, minute=0, second=0)
        t = api("POST", "/api/tournaments", organizer, {"name": name, "gameId": game, "maxParticipants": places,
                "startDate": start.isoformat(), "endDate": (start + dt.timedelta(hours=5)).isoformat()})
        tid = existing[name] = t["id"]
        if state == "DRAFT":
            continue
        api("PUT", f"/api/tournaments/{tid}/open", organizer)
        for u in entrants:
            api("POST", f"/api/tournaments/{tid}/register", u)
        if state == "OPEN":
            continue
        api("POST", f"/api/tournaments/{tid}/bracket", organizer)
        rounds = places.bit_length() - 1        # 8 joueurs : 3 tours ; 16 : 4 tours
        if state == "FINISHED":
            for rnd in range(1, rounds + 1):
                play(tid, rnd, organizer, skill)
                if rnd < rounds:
                    api("POST", f"/api/tournaments/{tid}/next-round", organizer)
            api("PUT", f"/api/tournaments/{tid}/finish", organizer)
        elif places == 16:                       # premier tour joué, deuxième en cours
            play(tid, 1, organizer, skill)
            api("POST", f"/api/tournaments/{tid}/next-round", organizer)
            play(tid, 2, organizer, skill, keep=3)
        else:
            play(tid, 1, organizer, skill, keep=2)
        print(f"  {name} : {len(entrants)} joueurs")
    print(f"Tournois : {len(plan)} créés")
    return existing


def seed_coaching():
    offers = listing(api("GET", "/api/coaching/offers"))
    if offers:
        return print("Coaching : déjà présent")
    created = [(c, api("POST", "/api/coaching/offers", c, {"gameId": g, "title": t, "description": d, "level": lv, "price": p, "durationMinutes": m}))
               for c, g, t, d, lv, p, m in OFFERS]
    slots = {}
    for coach in dict.fromkeys(c for c, _ in created):
        for day in range(1, 8):
            for hour in random.sample([10, 14, 16, 18, 20], 2):
                start = (NOW + dt.timedelta(days=day)).replace(hour=hour, minute=0, second=0)
                slots.setdefault(coach, []).append(api("POST", "/api/coaching/availabilities", coach,
                    {"startAt": start.isoformat(), "endAt": (start + dt.timedelta(minutes=60)).isoformat()}))

    # séances déjà faites : le créneau commence dans quelques secondes, puis la séance est terminée et notée
    # (une par coach : deux créneaux d'un même coach ne peuvent pas se chevaucher)
    done = [(created[1], "player"), (created[3], "skander.haddad"), (created[6], "ines.bouslama")]
    bookings = []
    for i, ((coach, offer), student) in enumerate(done):
        start = dt.datetime.now().replace(microsecond=0) + dt.timedelta(seconds=12 + i * 2)
        slot = api("POST", "/api/coaching/availabilities", coach, {"startAt": start.isoformat(), "endAt": (start + dt.timedelta(minutes=offer["durationMinutes"])).isoformat()})
        bookings.append((start, coach, student, book(offer, slot, coach, student)))
    for i, (start, coach, student, bid) in enumerate(bookings):
        time.sleep(max(0, (start - dt.datetime.now()).total_seconds() + 1))
        api("PATCH", f"/api/coaching/bookings/{bid}/complete", coach)
        rating, comment = REVIEWS[i]
        api("POST", f"/api/coaching/bookings/{bid}/feedback", student, {"rating": rating, "comment": comment})
        good, improve, goal = NOTES[i % len(NOTES)]
        api("POST", f"/api/coaching/bookings/{bid}/progress-note", coach, {"strengths": good, "toImprove": improve, "nextGoal": goal})
    # séances à venir : une confirmée, une qui attend la réponse du coach
    book(created[1][1], slots["coach"][2], "coach", "maram.oueslati")
    book(created[2][1], slots["coach"][4], "coach", "lina.zayani", confirm=False)
    print(f"Coaching : {len(created)} offres, {len(bookings) + 2} réservations")


def book(offer, slot, coach, student, confirm=True):
    bid = api("POST", "/api/coaching/bookings", student, {"offerId": offer["id"], "slotId": slot["id"]})["id"]
    api("POST", f"/api/coaching/bookings/{bid}/pay", student, {"paymentMethod": "pm_card_visa"})
    if confirm:
        api("PATCH", f"/api/coaching/bookings/{bid}/confirm", coach)
    return bid


def seed_store(ids):
    """Quelques joueurs dépensent leurs coins : l'objet équipé apparaît sur leur profil."""
    items = {i["name"]: i for i in api("GET", "/api/store/items")}
    wishes = [("player", "Champion Badge")] + [(username(f, l), name) for (f, l, _, _), name in zip(PLAYERS, [
        "Ahri popstar", "Glitchpop · Vandal", "Peely", "Golden Frame", "Victory Dance", "AK-47 | Redline", "Champion Badge", "Ninja Skin",
        "Carte héros : Juggernaut", "Golden Frame", "PROJET : Yasuo", "Kuronami · Vandal", "Drift", "Champion Badge", "Dragon Skin"])]
    bought = 0
    for user, name in wishes:
        if api("GET", f"/api/inventory/player/{ids[user]}", user):
            continue
        entry = api("POST", "/api/inventory/purchase", user, {"storeItemId": items[name]["id"]}, accept=(400, 402, 409, 422))
        if entry and "storeItem" in entry:
            api("PUT", f"/api/inventory/{entry['id']}/equip", user)
            bought += 1
    print(f"Boutique : {bought} achats")


def seed_recruitment(ids, tournaments):
    if api("GET", "/api/openings"):
        return print("Recrutement : déjà présent")
    users = {pid: u for u, pid in ids.items() if "." in u and u not in ("elyes.mabrouk", "olfa.zribi", "tarek.louati")}
    used, sent_total = {}, 0
    for n, (owner, org, game, title, role, elo, region, days, tournament, text, closed) in enumerate(OPENINGS):
        opening = api("POST", "/api/openings", owner, {"organizationId": org, "gameId": game, "tournamentId": tournaments.get(tournament),
                      "title": title, "description": text, "requiredRole": role, "minElo": elo, "region": region,
                      "deadline": str(NOW.date() + dt.timedelta(days=days))})
        if "féminine" in title:
            candidates = WOMEN
        else:
            ranking = listing(api("GET", f"/api/ratings?gameId={game}&size=100"))
            candidates = sorted((users[r["playerId"]] for r in ranking if r["elo"] >= elo and r["playerId"] in users), key=lambda u: used.get(u, 0))[:2 + n % 3]
        sent = []
        for i, u in enumerate(candidates):
            used[u] = used.get(u, 0) + 1
            answer = api("POST", "/api/applications", u, {"openingId": opening["id"], "message": MESSAGES[(n + i) % len(MESSAGES)]}, accept=(400, 409, 422))
            if "id" in answer:
                sent.append(answer["id"])
        sent_total += len(sent)
        # une offre sur quatre a déjà une réponse ; le reste attend le recruteur
        if sent and (closed or n % 4 == 0):
            api("PUT", f"/api/applications/{sent[0]}/accept", owner)
        if closed:
            for a in sent[1:]:
                api("PUT", f"/api/applications/{a}/reject", owner)
            api("PUT", f"/api/openings/{opening['id']}/close", owner)
    print(f"Recrutement : {len(OPENINGS)} offres, {sent_total} candidatures")


def seed_training(ids):
    n = 0
    for user, game in (("player", LOL), ("firas.dridi", LOL), ("sarra.bensalah", VAL)):
        path = f"/api/training/players/{ids[user]}/training-plans"
        if not api("GET", path, user):
            n += "id" in (api("POST", f"{path}?game_id={game}", user, accept=(404, 409)) or {})
    print(f"Smart Training : {n} plans d'entraînement")


def main():
    if os.environ.get("DEMO_DATA", "true").lower() != "true":
        return print("DEMO_DATA=false : aucune donnée de démonstration")
    began = time.time()
    ids = seed_profiles()
    tournaments = seed_tournaments(ids)
    # l'ELO et les coins arrivent par RabbitMQ : on laisse les derniers messages être traités
    time.sleep(6)
    seed_coaching()
    seed_store(ids)
    seed_recruitment(ids, tournaments)
    seed_training(ids)
    print(f"Terminé en {time.time() - began:.0f} s : {api('GET', '/api/stats')}")


if __name__ == "__main__":
    if hasattr(sys.stdout, "reconfigure"):
        sys.stdout.reconfigure(encoding="utf-8")
    main()

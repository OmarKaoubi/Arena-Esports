#!/usr/bin/env python3
"""Peuple NexusPlay avec une communauté tunisienne : ~50 joueurs, organisateurs et admins (vrais comptes Keycloak),
puis des tournois à tous les stades (brouillon, ouvert, en cours, terminé) avec leurs matchs.

Prérequis : Keycloak (8180), Eureka, match-tournament-service, rating-service et api-gateway démarrés. Python 3, aucune dépendance.
Mot de passe de chaque compte = son nom d'utilisateur (données de développement). Peut être relancé : les comptes et
tournois déjà présents sont ignorés.

    python scripts/seed_tunisia.py
"""
import json
import os
import random
import urllib.error
import urllib.parse
import urllib.request

KC = os.environ.get("KC", "http://localhost:8180")
GW = os.environ.get("GW", "http://localhost:8090")
KC_ADMIN = os.environ.get("KC_ADMIN", "admin")
KC_ADMIN_PASSWORD = os.environ.get("KC_ADMIN_PASSWORD", "admin")
random.seed(216)  # indicatif téléphonique de la Tunisie : résultat reproductible


# ----------------------------------------------------------------------------------------------- HTTP
def http(method, url, body=None, token=None, form=False):
    headers = {}
    data = None
    if body is not None:
        if form:
            data = urllib.parse.urlencode(body).encode()
            headers["Content-Type"] = "application/x-www-form-urlencoded"
        else:
            data = json.dumps(body).encode()
            headers["Content-Type"] = "application/json"
    elif method != "GET":
        data = b""
    if token:
        headers["Authorization"] = "Bearer " + token
    req = urllib.request.Request(url, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=30) as r:
            raw = r.read().decode()
            return r.status, (json.loads(raw) if raw else None), r.headers
    except urllib.error.HTTPError as e:
        raw = e.read().decode()
        try:
            return e.code, json.loads(raw), e.headers
        except ValueError:
            return e.code, raw, e.headers


def kc_token(user, password, realm="esport", client="esport-web"):
    realm_path = "master" if realm == "master" else realm
    s, b, _ = http("POST", f"{KC}/realms/{realm_path}/protocol/openid-connect/token",
                   {"grant_type": "password", "client_id": client, "username": user, "password": password}, form=True)
    if s != 200:
        raise SystemExit(f"Connexion Keycloak impossible pour {user} ({s}) : {b}")
    return b["access_token"]


# ----------------------------------------------------------------------------------------------- population
# (prénom, nom, ville)
PLAYERS = [
    ("Mohamed", "Trabelsi", "Tunis"), ("Ahmed", "Ben Ali", "Sfax"), ("Youssef", "Gharbi", "Sousse"),
    ("Amine", "Jebali", "Bizerte"), ("Walid", "Mejri", "Monastir"), ("Oussama", "Hammami", "Nabeul"),
    ("Aymen", "Chaabane", "Gabès"), ("Hamza", "Bouazizi", "Kairouan"), ("Bilel", "Ferchichi", "Djerba"),
    ("Slim", "Mansouri", "Hammamet"), ("Firas", "Dridi", "Gafsa"), ("Marwen", "Saidi", "Tozeur"),
    ("Anis", "Karray", "Mahdia"), ("Skander", "Haddad", "Tunis"), ("Ghassen", "Belhaj", "Sfax"),
    ("Rached", "Zouari", "Sousse"), ("Nizar", "Cherif", "Ariana"), ("Wassim", "Ayari", "Ben Arous"),
    ("Khalil", "Maaloul", "Tabarka"), ("Ilyes", "Messaoudi", "Béja"), ("Sofiane", "Tlili", "Jendouba"),
    ("Yassine", "Amri", "Kasserine"), ("Hichem", "Rebai", "Médenine"), ("Zied", "Khelifi", "Zarzis"),
    ("Mehdi", "Ouertani", "La Marsa"), ("Fedi", "Nasri", "Carthage"), ("Rami", "Bejaoui", "Sidi Bou Saïd"),
    ("Sarra", "Ben Salah", "Tunis"), ("Yosra", "Gharbi", "Sfax"), ("Ines", "Bouslama", "Sousse"),
    ("Nour", "Hamdi", "Monastir"), ("Mariem", "Jlassi", "Bizerte"), ("Rim", "Abidi", "Nabeul"),
    ("Hela", "Kammoun", "Mahdia"), ("Emna", "Boughanmi", "Kairouan"), ("Amal", "Sassi", "Gabès"),
    ("Cyrine", "Mabrouk", "Hammamet"), ("Ons", "Baccouche", "La Marsa"), ("Syrine", "Ben Youssef", "Ariana"),
    ("Farah", "Lahmar", "Djerba"), ("Rahma", "Belaïd", "Tozeur"), ("Molka", "Dhouib", "Gafsa"),
    ("Ghada", "Ennaceur", "Sfax"), ("Wided", "Khemiri", "Tunis"), ("Maram", "Oueslati", "Sousse"),
    ("Aya", "Triki", "Carthage"), ("Lina", "Zayani", "Tabarka"), ("Eya", "Chebbi", "Béja"),
    ("Khouloud", "Nciri", "Monastir"), ("Takwa", "Bouzid", "Nabeul"),
]
ORGANIZERS = [("Karim", "Jebali", "Tunis"), ("Sonia", "Mansouri", "Sousse"),
              ("Hatem", "Ben Rejeb", "Sfax"), ("Dorra", "Bouazizi", "Monastir")]
ADMINS = [("Slim", "Ferchichi", "Tunis"), ("Nadia", "Hammami", "La Marsa")]

BIOS = [
    "Joueur de {c}, fan de compétition depuis toujours.", "Gamer à {c}. Je joue tous les soirs après le travail.",
    "Représente {c} dans les tournois nationaux 🇹🇳", "Étudiant à {c}, ELO en hausse, café et clutch.",
    "Team {c} ! On vise le podium de la saison.", "Ancien des LAN parties de {c}, toujours prêt pour un duel.",
    "De {c} à Carthage Cup : le parcours continue.", "Je joue pour le fun, je reste pour la victoire. {c} 💪",
]
STAFF_BIO = "Organisateur de la scène esport tunisienne ({c}). Contactez-moi pour vos tournois."
ADMIN_BIO = "Administration NexusPlay — communauté esport tunisienne ({c})."


def strip_accents(s):
    table = str.maketrans("àâäéèêëîïôöùûüçÀÉÈ", "aaaeeeeiioouuucAEE")
    return s.translate(table)


def username(first, last):
    return strip_accents(f"{first}.{last}").lower().replace(" ", "")


# jeux : l'API ne connaît que des identifiants numériques
TOURNAMENTS = [
    # (nom, jeu, état, taille, date de début)
    ("Carthage Cup", 1, "FINISHED", 16, "2026-09-12T18:00:00"),
    ("Coupe de Tunis", 2, "FINISHED", 8, "2026-09-26T17:00:00"),
    ("Sousse Summer Open", 1, "FINISHED", 16, "2026-10-03T19:00:00"),
    ("Djerba Masters", 3, "FINISHED", 8, "2026-10-17T18:00:00"),
    ("Sfax Showdown", 2, "FINISHED", 16, "2026-10-31T18:30:00"),
    ("Bizerte Clash", 4, "FINISHED", 8, "2026-11-07T20:00:00"),
    ("Hammamet Pro League", 1, "FINISHED", 16, "2026-11-14T19:00:00"),
    ("Kairouan Legends", 3, "FINISHED", 8, "2026-11-21T18:00:00"),
    ("Ramadan Cup 2026", 1, "IN_PROGRESS", 16, "2026-12-04T21:00:00"),
    ("Monastir Championship", 2, "IN_PROGRESS", 8, "2026-12-05T17:00:00"),
    ("Nabeul Arena", 4, "IN_PROGRESS", 16, "2026-12-05T19:30:00"),
    ("Gabès Gaming Night", 3, "IN_PROGRESS", 8, "2026-12-05T21:00:00"),
    ("Tozeur Oasis Open", 1, "OPEN", 16, "2026-12-19T18:00:00"),
    ("Gafsa Rising Stars", 2, "OPEN", 8, "2026-12-20T17:00:00"),
    ("Tabarka Beach Cup", 3, "OPEN", 32, "2026-12-27T16:00:00"),
    ("Medina Masters", 1, "OPEN", 16, "2027-01-09T19:00:00"),
    ("Coupe de l'Indépendance", 2, "DRAFT", 16, "2027-03-20T18:00:00"),
    ("Festival Sidi Bou Saïd", 4, "DRAFT", 8, "2027-04-10T18:00:00"),
]


# ----------------------------------------------------------------------------------------------- Keycloak
def ensure_users(admin_token):
    s, roles, _ = http("GET", f"{KC}/admin/realms/esport/roles", token=admin_token)
    role = {r["name"]: r for r in roles}
    people = ([(f, l, c, "PLAYER") for f, l, c in PLAYERS] + [(f, l, c, "ORGANIZER") for f, l, c in ORGANIZERS]
              + [(f, l, c, "ADMIN") for f, l, c in ADMINS])
    created = 0
    for first, last, city, kind in people:
        u = username(first, last)
        body = {"username": u, "email": f"{u}@esport.tn", "firstName": first, "lastName": last, "enabled": True,
                "emailVerified": True, "credentials": [{"type": "password", "value": u, "temporary": False}]}
        s, _, h = http("POST", f"{KC}/admin/realms/esport/users", body, admin_token)
        if s == 201:
            created += 1
        s, found, _ = http("GET", f"{KC}/admin/realms/esport/users?username={urllib.parse.quote(u)}&exact=true", token=admin_token)
        uid = found[0]["id"]
        wanted = {"PLAYER": ["PLAYER"], "ORGANIZER": ["ORGANIZER", "PLAYER"], "ADMIN": ["ADMIN", "ORGANIZER", "PLAYER"]}[kind]
        http("POST", f"{KC}/admin/realms/esport/users/{uid}/role-mappings/realm", [role[r] for r in wanted], admin_token)
    return people, created


_cache = {}


def tok(u):
    """Jeton frais (les jetons Keycloak expirent vite : on se reconnecte toutes les 2 minutes)."""
    import time
    t, at = _cache.get(u, (None, 0))
    if time.time() - at > 120:
        t = kc_token(u, u)
        _cache[u] = (t, time.time())
    return t


def login_and_profile(people):
    """Chaque compte se connecte (crée son profil) puis personnalise son nom affiché et sa présentation."""
    tokens = {}
    for first, last, city, kind in people:
        u = username(first, last)
        t = tok(u)
        tokens[u] = t
        http("GET", f"{GW}/api/me", token=t)
        bio = (ADMIN_BIO if kind == "ADMIN" else STAFF_BIO if kind == "ORGANIZER" else random.choice(BIOS)).format(c=city)
        http("PUT", f"{GW}/api/me", {"displayName": f"{first} {last}", "bio": bio}, t)
    return tokens


# ----------------------------------------------------------------------------------------------- tournois
def pick_score():
    return random.choice([(3, 0), (3, 1), (3, 2), (2, 3), (1, 3), (0, 3), (2, 0), (2, 1), (1, 2), (0, 2)])


def matches_of(tid, org):
    s, b, _ = http("GET", f"{GW}/api/matches?tournamentId={tid}&size=100", token=org)
    return b["content"]


def play_round(tid, rnd, org, mode="all"):
    """mode: all = tout terminer ; some = en laisser en direct / planifiés."""
    todo = sorted((m for m in matches_of(tid, org) if m["round"] == rnd and m["status"] == "SCHEDULED"), key=lambda m: m["id"])
    for i, m in enumerate(todo):
        if mode == "some":
            if i >= len(todo) - 2:
                break                                  # les deux derniers restent planifiés
            if i == len(todo) - 3:
                http("PUT", f"{GW}/api/matches/{m['id']}/start", token=org)   # un match en direct
                continue
        http("PUT", f"{GW}/api/matches/{m['id']}/start", token=org)
        a, b = pick_score()
        http("PUT", f"{GW}/api/matches/{m['id']}/finish", {"firstPlayerScore": a, "secondPlayerScore": b}, org)


def seed_tournaments(tokens, orgs, player_users):
    org_users = list(orgs)
    for idx, (name, game, state, size, start) in enumerate(TOURNAMENTS):
        organizer_user = org_users[idx % len(org_users)]
        organizer = tok(organizer_user)
        s, found, _ = http("GET", f"{GW}/api/tournaments?q={urllib.parse.quote(name)}&size=5", token=organizer)
        if s == 200 and any(t["name"] == name for t in found["content"]):
            print(f"  = {name} (déjà présent)")
            continue
        end = start[:11] + "23:30:00"
        s, t, _ = http("POST", f"{GW}/api/tournaments", {"name": name, "gameId": game, "startDate": start, "endDate": end,
                                                           "maxParticipants": size}, organizer)
        tid = t["id"]
        if state == "DRAFT":
            print(f"  + {name} [brouillon]")
            continue
        http("PUT", f"{GW}/api/tournaments/{tid}/open", token=organizer)
        if state == "OPEN":
            count = random.choice([size, size - 1, size * 3 // 4, size // 2, size // 3]) if size < 32 else 21
            count = max(2, min(size, count))
        else:
            count = size
        for u in random.sample(player_users, count):
            http("POST", f"{GW}/api/tournaments/{tid}/register", token=tok(u))
        if state == "OPEN":
            print(f"  + {name} [ouvert {count}/{size}]")
            continue
        http("POST", f"{GW}/api/tournaments/{tid}/bracket", token=organizer)
        rounds = size.bit_length() - 1                      # 8 -> 3 tours, 16 -> 4 tours
        if state == "FINISHED":
            for rnd in range(1, rounds + 1):
                play_round(tid, rnd, organizer, "all")
                if rnd < rounds:
                    http("POST", f"{GW}/api/tournaments/{tid}/next-round", token=organizer)
            http("PUT", f"{GW}/api/tournaments/{tid}/finish", token=organizer)
        elif size == 16:                                    # en cours : 1er tour joué, 2e tour en direct / planifié
            play_round(tid, 1, organizer, "all")
            http("POST", f"{GW}/api/tournaments/{tid}/next-round", token=organizer)
            play_round(tid, 2, organizer, "some")
        else:                                               # en cours : 1er tour partiellement joué
            play_round(tid, 1, organizer, "some")
        print(f"  + {name} [{'terminé' if state == 'FINISHED' else 'en cours'} {size} joueurs]")


def main():
    admin = kc_token(KC_ADMIN, KC_ADMIN_PASSWORD, realm="master", client="admin-cli")
    people, created = ensure_users(admin)
    print(f"Comptes : {len(people)} ({created} créés) — {len(PLAYERS)} joueurs, {len(ORGANIZERS)} organisateurs, {len(ADMINS)} admins")
    tokens = login_and_profile(people)
    player_users = [username(f, l) for f, l, c in PLAYERS + ORGANIZERS]   # les organisateurs jouent aussi
    print("Tournois :")
    seed_tournaments(tokens, [username(f, l) for f, l, c in ORGANIZERS + ADMINS[:1]], player_users)
    s, stats, _ = http("GET", f"{GW}/api/stats")
    print("Stats :", stats)


if __name__ == "__main__":
    main()

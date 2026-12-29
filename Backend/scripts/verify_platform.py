#!/usr/bin/env python3
"""Vérifie la plateforme démarrée, à travers la gateway et avec de vrais jetons Keycloak : registre, documentation,
401, 403, CRUD de chaque microservice, scénario métier complet et, avec --panne, l'arrêt puis le retour d'un service.

    python Backend/scripts/verify_platform.py            (environ 30 s)
    python Backend/scripts/verify_platform.py --panne    (arrête et redémarre rating-service)

Le scénario joue un vrai match : l'ELO et les coins changent. Pour retrouver les données de départ :
docker compose down -v, puis docker compose up -d.
"""
import datetime as dt
import json
import subprocess
import sys
import time
import urllib.request

from demo_data import GW, LOL, http, listing, token

EUREKA = "http://localhost:8761"
failures = []


def check(label, ok, detail=""):
    print(f"  {'OK   ' if ok else 'ECHEC'} {label}" + (f"  ({detail})" if detail != "" else ""))
    if not ok:
        failures.append(label)
    return ok


def call(method, path, user=None, body=None):
    return http(method, GW + path, body, token(user) if user else None)


def expect(label, wanted, method, path, user=None, body=None):
    status, b = call(method, path, user, body)
    check(label, status == wanted, f"{method} {path} -> {status}" + ("" if status == wanted else f" {str(b)[:200]}"))
    return b


def wait_until(test, seconds=20):
    end = time.time() + seconds
    while time.time() < end:
        value = test()
        if value:
            return value
        time.sleep(0.5)
    return None


def services_up():
    req = urllib.request.Request(EUREKA + "/eureka/apps", headers={"Accept": "application/json"})
    apps = json.load(urllib.request.urlopen(req, timeout=10))["applications"]["application"]
    return {a["name"].lower() for a in apps if any(i["status"] == "UP" for i in a["instance"])}


def registry():
    print("E1 · Eureka et gateway")
    up = services_up()
    wanted = {"api-gateway", "match-tournament-service", "rating-service", "coaching-service", "wallet-service",
              "store-inventory-service", "recruitment-service", "smart-training-service", "stream-service"}
    check("neuf services inscrits", wanted <= up, ", ".join(sorted(up)))
    print("I2 · OpenAPI par la gateway")
    for s in sorted(wanted - {"api-gateway"}):
        status, doc = http("GET", f"{GW}/{s}/v3/api-docs")
        ok = status == 200 and doc["paths"] and doc["components"].get("schemas") and doc["components"].get("securitySchemes")
        check(s, bool(ok), f"{len(doc['paths'])} chemins" if ok else status)


def schedule():
    print("Coaching · planning public")
    coach = listing(call("GET", "/api/coaching/offers")[1])[0]["coachId"]
    slots, free = (call("GET", f"/api/coaching/coaches/{coach}/{x}")[1] for x in ("schedule", "slots"))
    check("les créneaux occupés sont visibles, sans le nom du joueur",
          len(slots) >= len(free) == sum(not s["booked"] for s in slots) and all("playerId" not in s for s in slots), f"{len(free)} libres sur {len(slots)}")


def starter():
    print("Smart Training · joueur sans match")
    me = call("GET", "/api/me", "organizer")[1]["id"]
    plan = call("GET", f"/api/training/players/{me}/starter-plan?game_id={LOL}", "organizer")[1]
    check("un plan de départ est proposé, avec ses raisons", len(plan.get("weeks", [])) == 4 and bool(plan.get("basis")), " ".join(plan.get("basis", []))[:90])


def security():
    print("E2 · Sécurité")
    writes = {"match-tournament": ("POST", "/api/tournaments"), "rating": ("POST", "/api/ratings"), "coaching": ("POST", "/api/coaching/offers"),
              "wallet": ("GET", "/api/wallets"), "store": ("POST", "/api/store/items"), "recruitment": ("POST", "/api/openings"),
              "smart-training": ("POST", "/api/training/organisations"), "stream": ("GET", "/api/admin/streams")}
    bodies = {
        "match-tournament": {"name": "Refusé", "gameId": 1, "maxParticipants": 8}, "rating": {"playerId": "x", "playerName": "x", "gameId": 1, "elo": 1000},
        "coaching": {"gameId": 1, "title": "Refusé", "level": "BEGINNER", "price": 10, "durationMinutes": 60},
        "store": {"name": "Refusé", "type": "SKIN", "price": 10, "available": True},
        "recruitment": {"organizationId": 1, "gameId": 1, "title": "Refusé"},
        "smart-training": {"name": "Refusé", "city": "Tunis", "game_id": 1, "target_elo": 1000, "min_matches": 1, "min_win_rate": 1}}
    for s, (m, p) in writes.items():
        expect(f"{s} : 401 sans jeton", 401, m, p, None, bodies.get(s))
        expect(f"{s} : 403 pour un simple joueur", 403, m, p, "player", bodies.get(s))
    me = call("GET", "/api/me", "player")[1]["id"]
    expect("chemins /internal fermés, même pour l'admin", 403, "PUT", f"/wallet-service/internal/wallets/player/{me}/credit?amount=1", "admin")
    status, _ = http("GET", GW + "/api/me", token="un.faux.jeton")
    check("jeton falsifié refusé", status == 401, status)


def crud():
    """Créer, lire, modifier, supprimer par la gateway, une erreur de validation et une ressource absente."""
    print("I1 · CRUD de chaque microservice")
    stamp = str(int(time.time()))
    admin_id = call("GET", "/api/me", "admin")[1]["id"]
    soon = dt.date.today() + dt.timedelta(days=20)
    cases = [
        ("match-tournament", "organizer", "admin", "/api/tournaments", {"name": "Contrôle " + stamp, "gameId": 1, "maxParticipants": 8}, {"maxParticipants": 16}, {"name": ""}),
        ("rating", "admin", "admin", "/api/ratings", {"playerId": "controle-" + stamp, "playerName": "Contrôle", "gameId": 1, "elo": 1000}, {"elo": 1100}, {"elo": -5}),
        ("coaching", "coach", "coach", "/api/coaching/offers", {"gameId": 1, "title": "Contrôle " + stamp, "description": "x", "level": "BEGINNER", "price": 10, "durationMinutes": 60}, {"price": 12}, {"durationMinutes": 1}),
        ("store", "admin", "admin", "/api/store/items", {"name": "Contrôle " + stamp, "description": "x", "type": "BADGE", "price": 10, "available": True}, {"price": 20}, {"price": -1}),
        ("recruitment", "recruiter", "recruiter", "/api/openings", {"organizationId": 1, "gameId": 1, "title": "Contrôle " + stamp, "requiredRole": "Support", "minElo": 0, "region": "Afrique", "deadline": str(soon)}, {"minElo": 900}, {"title": ""}),
        ("smart-training", "admin", "admin", "/api/training/organisations", {"name": "Contrôle " + stamp, "city": "Tunis", "game_id": 1, "target_elo": 1000, "min_matches": 1, "min_win_rate": 10}, {"target_elo": 1100}, {"target_elo": -1}),
    ]
    for name, owner, deleter, path, body, change, bad in cases:
        b = expect(f"{name} : création", 201, "POST", path, owner, body)
        if not isinstance(b, dict):
            continue
        key = f"{path}/{b['id']}" if name != "rating" else f"{path}/players/{body['playerId']}"
        suffix = "?gameId=1" if name == "rating" else ""
        update = {"elo": 1100, "wins": 1, "losses": 0} if name == "rating" else {**body, **change}
        expect(f"{name} : lecture", 200, "GET", key + suffix, owner)
        expect(f"{name} : modification", 200, "PUT", key + suffix, owner, update)
        problem = expect(f"{name} : données invalides", 400, "POST", path, owner, {**body, **bad})
        check(f"{name} : erreur au format Problem Details", isinstance(problem, dict) and {"title", "status", "detail"} <= set(problem))
        expect(f"{name} : suppression", 204, "DELETE", key + suffix, deleter)
        if name != "coaching":      # une offre supprimée est seulement désactivée : ses réservations restent lisibles
            expect(f"{name} : absent ensuite", 404, "GET", key + suffix, owner)
    wallet = expect("wallet : création", 201, "POST", "/api/wallets", "admin", {"playerId": "controle-" + stamp, "balance": 100})
    if isinstance(wallet, dict):
        expect("wallet : lecture", 200, "GET", f"/api/wallets/{wallet['id']}", "admin")
        expect("wallet : modification (crédit)", 200, "PUT", f"/api/wallets/player/controle-{stamp}/credit?amount=50", "admin")
        expect("wallet : montant invalide", 400, "PUT", f"/api/wallets/player/controle-{stamp}/credit?amount=-5", "admin")
        expect("wallet : suppression", 204, "DELETE", f"/api/wallets/{wallet['id']}", "admin")
    s = expect("stream : création", 201, "POST", "/api/streams", "player", {"title": "Contrôle " + stamp, "gameCode": "league-of-legends", "gameName": "League of Legends", "platform": "TWITCH", "streamUrl": "https://www.twitch.tv/nexusplay"})
    if isinstance(s, dict):
        expect("stream : lecture", 200, "GET", f"/api/streams/{s['id']}")
        expect("stream : modification", 200, "PUT", f"/api/streams/{s['id']}", "player", {"title": "Modifié " + stamp, "gameCode": "league-of-legends", "gameName": "League of Legends", "platform": "TWITCH", "streamUrl": "https://www.twitch.tv/nexusplay"})
        expect("stream : données invalides", 400, "POST", "/api/streams", "player", {"title": "", "gameCode": "league-of-legends", "gameName": "League of Legends", "platform": "TWITCH"})
        expect("stream : suppression", 204, "DELETE", f"/api/admin/streams/{s['id']}", "admin")


def elo(player):
    for r in call("GET", f"/api/players/{player}")[1].get("ratings") or []:
        if r["gameId"] == LOL:
            return r["elo"], r["wins"] + r["losses"]
    return 1000, 0


def scenario():
    print("I4 · Scénario complet")
    me = expect("1. Yacine se connecte", 200, "GET", "/api/me", "player")["id"]
    coins = call("GET", f"/api/wallets/player/{me}", "player")[1]["balance"]
    before, played = elo(me)
    start = (dt.datetime.now() + dt.timedelta(hours=3)).replace(microsecond=0)
    t = expect("2. Leïla crée un tournoi League of Legends", 201, "POST", "/api/tournaments", "organizer",
               {"name": f"Coupe du soir {start:%d/%m %H:%M}", "gameId": LOL, "maxParticipants": 2, "startDate": start.isoformat()})["id"]
    expect("   et ouvre les inscriptions", 200, "PUT", f"/api/tournaments/{t}/open", "organizer")
    expect("3. Yacine s'inscrit", 200, "POST", f"/api/tournaments/{t}/register", "player")
    expect("   une deuxième inscription est refusée", 409, "POST", f"/api/tournaments/{t}/register", "player")
    expect("   Mohamed s'inscrit", 200, "POST", f"/api/tournaments/{t}/register", "mohamed.trabelsi")
    plans = f"/api/training/players/{me}/training-plans"
    call("POST", f"{plans}?game_id={LOL}", "player")
    expect("4. Tirage au sort", 201, "POST", f"/api/tournaments/{t}/bracket", "organizer")
    m = listing(call("GET", f"/api/matches?tournamentId={t}&size=5")[1])[0]
    expect("5. Le match commence", 200, "PUT", f"/api/matches/{m['id']}/start", "organizer")
    mine_first = m["firstPlayerId"] == me
    expect("   un joueur ne peut pas saisir le score", 403, "PUT", f"/api/matches/{m['id']}/finish", "player", {"firstPlayerScore": 3, "secondPlayerScore": 0})
    expect("   Leïla saisit 3 - 1 pour Yacine", 200, "PUT", f"/api/matches/{m['id']}/finish", "organizer",
           {"firstPlayerScore": 3 if mine_first else 1, "secondPlayerScore": 1 if mine_first else 3})
    check("Eureka : rating-service est de nouveau UP", bool(wait_until(lambda: "rating-service" in services_up(), 60)))
    after = wait_until(lambda: (lambda e: e if e[1] > played else None)(elo(me)))
    check("6. RabbitMQ : l'ELO du profil augmente (OpenFeign vers rating)", bool(after) and after[0] > before, f"{before} -> {after and after[0]}")
    rich = wait_until(lambda: (lambda b: b if b > coins else None)(call("GET", f"/api/wallets/player/{me}", "player")[1]["balance"]))
    check("7. RabbitMQ : le vainqueur gagne 50 coins", rich == coins + 50, f"{coins} -> {rich}")
    old = wait_until(lambda: any(p["outdated"] for p in call("GET", plans, "player")[1] if p["gameId"] == LOL))
    check("8. RabbitMQ : le plan d'entraînement est à refaire", bool(old))
    items = call("GET", "/api/store/items")[1]
    item = min((i for i in items if i["available"]), key=lambda i: i["price"])
    owned = {i["storeItem"]["id"] for i in call("GET", f"/api/inventory/player/{me}", "player")[1]}
    if item["id"] in owned:
        entry = next(i for i in call("GET", f"/api/inventory/player/{me}", "player")[1] if i["storeItem"]["id"] == item["id"])
        call("DELETE", f"/api/inventory/{entry['id']}/refund", "player")
    balance = call("GET", f"/api/wallets/player/{me}", "player")[1]["balance"]
    bought = expect(f"9. Achat « {item['name']} » (OpenFeign vers wallet)", 201, "POST", "/api/inventory/purchase", "player", {"storeItemId": item["id"]})
    left = call("GET", f"/api/wallets/player/{me}", "player")[1]["balance"]
    check("   le portefeuille est débité", left == balance - item["price"], f"{balance} -> {left}")
    expect("   l'objet est équipé", 200, "PUT", f"/api/inventory/{bought['id']}/equip", "player")
    high = call("POST", "/api/openings", "recruiter", {"organizationId": 1, "gameId": LOL, "title": "Niveau professionnel", "requiredRole": "Mid", "minElo": 2500,
                                                       "region": "Afrique", "deadline": str(dt.date.today() + dt.timedelta(days=20))})[1]
    expect("10. Candidature refusée si l'ELO est trop bas (OpenFeign vers rating)", 409, "POST", "/api/applications", "player", {"openingId": high["id"]})
    call("DELETE", f"/api/openings/{high['id']}", "recruiter")
    openings = [o for o in listing(call("GET", "/api/openings")[1]) if o["status"] == "OPEN" and (o["minElo"] or 0) <= after[0]]
    sent = None
    for o in openings:
        status, sent = call("POST", "/api/applications", "player", {"openingId": o["id"], "message": "Disponible tous les soirs."})
        if status == 201:
            break
    check("    candidature acceptée quand l'ELO suffit", isinstance(sent, dict) and "id" in sent, o["title"])
    owner = {"recruiter": "recruiter", "tarek": "tarek.louati"}
    note = wait_until(lambda: any("Yacine" in json.dumps(call("GET", "/api/me/notifications", u)[1], ensure_ascii=False) for u in owner.values()))
    check("11. RabbitMQ : le recruteur est prévenu", bool(note))


def outage():
    print("E3 · Panne de rating-service")
    compose = ["docker", "compose", "-f", __file__.replace("\\", "/").rsplit("/scripts/", 1)[0] + "/docker-compose.yml"]
    me = call("GET", "/api/me", "player")[1]["id"]
    before, played = elo(me)
    subprocess.run(compose + ["stop", "rating-service"], check=True, capture_output=True)
    try:
        check("Eureka ne compte plus rating-service parmi les services UP", bool(wait_until(lambda: "rating-service" not in services_up(), 15)))
        time.sleep(6)
        status, b = call("GET", "/api/ratings?gameId=1")
        check("la gateway répond 503 en Problem Details", status == 503 and b.get("status") == 503, b.get("detail") if isinstance(b, dict) else b)
        status, profile = call("GET", f"/api/players/{me}")
        check("le profil s'affiche sans l'ELO (repli OpenFeign)", status == 200 and not profile.get("ratings"), status)
        expect("les autres services continuent", 200, "GET", "/api/tournaments")
        t = call("POST", "/api/tournaments", "organizer", {"name": f"Coupe de secours {dt.datetime.now():%H:%M:%S}", "gameId": LOL, "maxParticipants": 2})[1]["id"]
        call("PUT", f"/api/tournaments/{t}/open", "organizer")
        for u in ("player", "firas.dridi"):
            call("POST", f"/api/tournaments/{t}/register", u)
        call("POST", f"/api/tournaments/{t}/bracket", "organizer")
        m = listing(call("GET", f"/api/matches?tournamentId={t}&size=5")[1])[0]
        call("PUT", f"/api/matches/{m['id']}/start", "organizer")
        expect("un match se termine pendant la panne", 200, "PUT", f"/api/matches/{m['id']}/finish", "organizer", {"firstPlayerScore": 2, "secondPlayerScore": 0})
    finally:
        subprocess.run(compose + ["start", "rating-service"], check=True, capture_output=True)
    check("Eureka : rating-service est de nouveau UP", bool(wait_until(lambda: "rating-service" in services_up(), 60)))
    after = wait_until(lambda: (lambda e: e if e[1] > played else None)(elo(me)), 60)
    check("au retour, le message en attente est traité : ELO à jour", bool(after), f"{before} -> {after and after[0]}")


if __name__ == "__main__":
    if hasattr(sys.stdout, "reconfigure"):
        sys.stdout.reconfigure(encoding="utf-8")
    began = time.time()
    if "--panne" in sys.argv:
        outage()
    else:
        registry()
        security()
        schedule()
        starter()
        crud()
        scenario()
    print(f"\n{'TOUT EST BON' if not failures else str(len(failures)) + ' ECHEC(S) : ' + '; '.join(failures)} ({time.time() - began:.0f} s)")
    sys.exit(bool(failures))

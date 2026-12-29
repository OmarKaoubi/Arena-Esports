import httpx
from cryptography.hazmat.primitives.asymmetric import rsa
from fastapi import HTTPException

from app import auth
from app.platform import _streaks

PLANS = "/api/players/p-1/training-plans"
ORG = {"name": "Gabès Storm", "city": "Gabès", "game_id": 1, "target_elo": 1000, "min_matches": 1, "min_win_rate": 10}


def test_statistics_are_seen_from_the_players_side(client, tournaments):
    s = client.get("/api/players/p-1/stats").json()
    game = s["games"][0]
    assert (game["winRate"], game["rank"], game["rankedPlayers"]) == (67, 2, 2)
    assert game["recentForm"] == ["D", "V", "V"]                    # du plus récent au plus ancien
    assert (game["roundsWon"], game["roundsLost"]) == (4, 3)
    assert (game["bestStreak"], game["currentStreak"]) == (2, "1 D")
    last, middle, first = s["history"]
    assert (last["opponent"], last["won"], last["tournament"]) == ("P-3", False, "Match amical")
    assert (middle["score"], middle["opponentScore"]) == (2, 1)     # il était second dans ce match
    assert first["tournament"] == "Carthage Cup"


def test_streaks():
    assert _streaks([]) == (0, "—")
    assert _streaks([True, True, False, True]) == (2, "1 V")


def test_unknown_or_malicious_identifiers_are_refused(client, tournaments):
    assert client.get("/api/players/nobody/stats").status_code == 404
    assert client.get("/api/players/p-1%3Fadmin=1/stats").status_code == 404


def test_organisations_are_sorted_by_compatibility_for_the_players_games(client, tournaments):
    fits = client.get("/api/players/p-1/matches-fit").json()
    assert {f["organisation"]["name"] for f in fits} == {"Carthage Wolves", "Sfax Titans"}      # jeu 1 seulement
    assert [f["score"] for f in fits] == sorted((f["score"] for f in fits), reverse=True)


def test_optional_services_may_be_stopped(client, tournaments):
    tournaments["/api/streams"] = tournaments["/api/coaching/offers"] = HTTPException(503, "arrêté")
    assert client.get("/api/players/p-1/streams").json() == []
    assert client.get("/api/players/p-1/coaching").json() == []


def test_the_three_cheapest_coaching_offers_of_the_players_games(client, tournaments):
    def offer(i, price, game=1, coach="p-2"):
        return {"id": i, "gameId": game, "coachId": coach, "title": "Aim", "level": "BEGINNER", "price": price, "durationMinutes": 60}
    tournaments["/api/coaching/offers"] = [offer(1, 40), offer(2, 10), offer(3, 30), offer(4, 20), offer(5, 1, game=2),
                                           offer(6, 5, coach="p-1")]     # la sienne n'est pas proposée
    r = client.get("/api/players/p-1/coaching").json()
    assert [o["id"] for o in r] == [2, 4, 3] and r[0]["coach"] == "Yassine"


def test_a_player_creates_and_reads_only_their_own_plans(client, tournaments, token):
    assert client.post(PLANS + "?game_id=1").status_code == 401
    assert client.post(PLANS + "?game_id=1", headers=token("p-2")).status_code == 403
    assert client.post(PLANS + "?game_id=4", headers=token()).status_code == 422
    created = client.post(PLANS + "?game_id=1", headers=token())
    assert created.status_code == 201 and created.json()["playerName"] == "Amine" and not created.json()["outdated"]
    assert len(client.get(PLANS, headers=token()).json()) == 1
    assert client.get(PLANS, headers=token("p-2")).status_code == 403
    assert client.get(PLANS, headers=token("org", "ORGANIZER")).status_code == 200


def test_expired_forged_and_foreign_tokens_are_refused(client, token):
    other_key = rsa.generate_private_key(public_exponent=65537, key_size=2048)
    for bad in (token(ttl=-10), token(key=other_key), token(issuer="http://ailleurs/realms/esport"),
                {"Authorization": "Bearer abc"}):
        assert client.get(PLANS, headers=bad).status_code == 401


def test_only_staff_creates_organisations(client, token):
    assert client.post("/api/organisations", json=ORG, headers=token("p-1", "PLAYER")).status_code == 403
    staff = token("org", "ORGANIZER")
    assert client.post("/api/organisations", json=ORG, headers=staff).status_code == 201
    assert client.post("/api/organisations", json=ORG, headers=staff).status_code == 409
    assert client.post("/api/organisations", json={**ORG, "name": "Autre", "min_win_rate": 101}, headers=staff).status_code == 422


def test_blocked_and_deleted_accounts_are_refused_with_a_valid_token(client, token, monkeypatch):
    monkeypatch.setattr(auth, "ACCOUNT_STATUS_URL", "http://platform")
    calls = []

    def get(url, timeout):
        calls.append(url)
        if "down" in url:
            raise httpx.ConnectError("arrêté")
        return httpx.Response(200, json={"status": url.split("/")[-2]})

    monkeypatch.setattr(auth.httpx, "get", get)

    def read(player):
        return client.get(f"/api/players/{player}/training-plans", headers=token(player))

    assert read("BLOCKED").status_code == 403 and "bloqué" in read("BLOCKED").json()["detail"]
    assert len(calls) == 1                                          # réponse gardée 10 s
    assert "supprimé" in read("DELETED").json()["detail"]
    assert read("ACTIVE").status_code == 200
    assert read("down").status_code == 200                          # une panne ne bloque personne

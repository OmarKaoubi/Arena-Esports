from datetime import date, timedelta
from types import SimpleNamespace

import pytest

from app import platform
from app.starter import GENERIC, SKILLS, starter_plan

TODAY = date(2027, 1, 1)
LOL = {"id": 1, "slug": "league-of-legends", "active": True}
VAL = {"id": 2, "slug": "valorant", "active": True}
NEW = "/api/training/players/p-9"


def event(days, registered=True):
    return {"id": 5, "name": "Oasis Open", "startDate": f"{TODAY + timedelta(days=days)}T18:00:00", "registered": registered}


def test_the_plan_follows_the_declared_level_and_hours():
    beginner, expert = (starter_plan(LOL, level, 5, today=TODAY) for level in ("DEBUTANT", "COMPETITEUR"))
    assert beginner["focus"][0]["title"] == "Récolte des sbires" and expert["focus"][0]["title"] == "Vision et carte"
    assert beginner["targetElo"] == 1030
    assert beginner["weeks"][0]["sessions"][0].startswith("120 min") and len(beginner["weeks"]) == 4
    assert starter_plan(LOL, "DEBUTANT", 10, today=TODAY)["weeks"][0]["sessions"][0].startswith("240 min")


@pytest.mark.parametrize("days, week", [(0, 1), (1, 1), (7, 2), (27, 4)])
def test_the_week_of_the_tournament_is_prepared(days, week):
    weeks = starter_plan(LOL, "DEBUTANT", 5, event(days), today=TODAY)["weeks"]
    assert [w["week"] for w in weeks if w["theme"] == "Tournoi : Oasis Open"] == [week]
    if week < 4:
        assert "premier match de tournoi" in weeks[week]["sessions"][2]


def test_a_drawn_match_is_prepared_this_week_even_if_the_tournament_has_started():
    rival = {"name": "Wassim", "elo": None, "winRate": None}
    for e, theme in ((event(-2), "Tournoi : Oasis Open"), (None, "Ton premier match")):
        first = starter_plan(LOL, "DEBUTANT", 5, e, rival, today=TODAY)["weeks"][0]
        assert first["theme"] == theme and "Wassim" in first["sessions"][3]


def test_a_distant_or_unjoined_tournament_changes_no_week():
    for e in (event(28), event(3, registered=False), {**event(3), "startDate": None}):
        assert not any("Tournoi :" in w["theme"] for w in starter_plan(LOL, "DEBUTANT", 5, e, today=TODAY)["weeks"])


def test_the_reasons_name_the_opponent_and_the_club():
    club = SimpleNamespace(name="Sfax Titans", min_matches=4, min_win_rate=50)
    text = " ".join(starter_plan(LOL, "REGULIER", 5, event(1), {"name": "Wassim", "elo": 1016, "winRate": 60}, club, TODAY)["basis"])
    for expected in ("joueur régulier", "commence demain", "Wassim (1016 ELO, 60 % de victoires)", "Sfax Titans, à partir de 4"):
        assert expected in text
    assert "sans match classé" in " ".join(starter_plan(LOL, "REGULIER", 5, None, {"name": "W", "elo": None, "winRate": None}, today=TODAY)["basis"])


def test_every_game_has_four_exercises_and_a_new_game_gets_general_ones():
    assert all(len(s) == 4 for s in SKILLS.values())
    assert starter_plan({"id": 99, "slug": "nouveau"}, "DEBUTANT", 5)["focus"][0]["title"] == GENERIC[0][0]


@pytest.fixture
def newcomer(tournaments):
    def t(i, game, days, registered=False, status="OPEN"):
        return {"id": i, "name": f"T{i}", "gameId": game, "status": status, "registered": registered,
                "startDate": f"{date.today() + timedelta(days=days)}T18:00:00"}
    tournaments.update({"/api/players/p-9": {"displayName": "Test", "ratings": []}, "/api/games": [LOL, VAL],
                        "/api/matches": {"content": []},
                        "/api/tournaments": {"content": [t(1, 1, 1), t(2, 2, 5, True), t(3, 2, 3, True, "CANCELLED"), t(4, 1, -2, True)]}})
    return tournaments


def test_the_game_comes_from_the_players_next_tournament(client, newcomer, token):
    plan = client.get(NEW + "/starter-plan", headers=token("p-9")).json()
    assert plan["gameId"] == 2 and plan["tournament"]["name"] == "T2" and plan["tournament"]["registered"]
    assert "Bizerte Sharks" in " ".join(plan["basis"])                  # club le plus accessible du jeu 2
    other = client.get(NEW + "/starter-plan?game_id=1&level=REGULIER", headers=token("p-9")).json()
    assert other["tournament"] == {**other["tournament"], "name": "T1", "registered": False}


def test_a_scheduled_match_gives_the_opponent(client, newcomer, token):
    newcomer["/api/matches"] = {"content": [{"id": 1, "gameId": 1, "tournamentId": 1, "firstPlayerId": "p-1", "firstPlayerName": "Amine",
                                             "secondPlayerId": "p-9", "secondPlayerName": "Test", "scheduledAt": None}]}
    plan = client.get(NEW + "/starter-plan", headers=token("p-9")).json()
    assert plan["gameId"] == 1 and "Amine (1020 ELO, 67 % de victoires)" in " ".join(plan["basis"])


def test_the_token_is_forwarded_only_for_the_player(client, newcomer, token, monkeypatch):
    seen, get = [], platform._get
    monkeypatch.setattr(platform, "_get", lambda path, params=None, tok=None: (seen.append(tok) if path == "/api/tournaments" else None, get(path, params))[1])
    client.get(NEW + "/starter-plan", headers=token("p-9"))
    client.get(NEW + "/starter-plan", headers=token("o-1", "ORGANIZER"))
    assert seen[0] and seen[1] is None                                  # sinon : les inscriptions de l'organisateur


def test_access_and_validation(client, newcomer, token):
    assert client.get(NEW + "/starter-plan").status_code == 401
    assert client.get(NEW + "/starter-plan", headers=token("p-2")).status_code == 403
    for query, status in (("game_id=77", 404), ("level=EXPERT", 400), ("hours=50", 400)):
        assert client.get(f"{NEW}/starter-plan?{query}", headers=token("p-9")).status_code == status


def test_a_starter_plan_is_saved_and_real_matches_replace_it(client, newcomer, tournaments, token):
    plans = NEW + "/training-plans?game_id=1"
    assert client.post(plans, headers=token("p-9")).status_code == 409  # niveau non indiqué
    saved = client.post(plans + "&level=REGULIER&hours=8", headers=token("p-9")).json()
    assert saved["starter"] and (saved["declaredLevel"], saved["weeklyHours"]) == ("REGULIER", 8)
    assert client.get(NEW + "/training-plans", headers=token("p-9")).json()[0]["id"] == saved["id"]
    tournaments["/api/players/p-9"]["ratings"] = [{"gameId": 1, "elo": 984, "matchesPlayed": 1, "wins": 0, "losses": 1}]
    assert "starter" not in client.post(plans + "&level=REGULIER", headers=token("p-9")).json()

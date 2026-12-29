from types import SimpleNamespace

import pytest

from app.engine import fit_score, training_plan


def stats(**kw):
    return {"elo": 1050, "matches": 10, "winRate": 60, "recentForm": ["V", "V", "V", "D", "V"],
            "roundsWon": 20, "roundsLost": 10, **kw}


def org(**kw):
    return SimpleNamespace(**{"target_elo": 1050, "min_matches": 5, "min_win_rate": 50, **kw})


def test_a_player_who_meets_every_expectation_is_an_excellent_match():
    r = fit_score(stats(recentForm=["V"] * 5), org())
    assert (r["score"], r["verdict"]) == (100, "Excellent profil")


def test_missing_elo_and_no_match_lower_the_score():
    assert fit_score(stats(elo=1000, recentForm=[]), org())["breakdown"][0]["points"] == 20      # 50 ELO manquants
    r = fit_score(stats(elo=0, matches=0, winRate=0, recentForm=[]), org())
    assert (r["score"], r["verdict"]) == (0, "Pas encore prêt")


def test_an_organisation_without_requirement_does_not_divide_by_zero():
    r = fit_score(stats(matches=0, winRate=0, recentForm=[]), org(min_matches=0, min_win_rate=0))
    assert r["score"] == 85


@pytest.mark.parametrize("elo, level, hours", [(999, "débutant", 5), (1000, "intermédiaire", 7), (1040, "avancé", 10)])
def test_the_level_sets_the_weekly_hours(elo, level, hours):
    plan = training_plan(stats(elo=elo))
    assert plan["level"] == level and plan["targetElo"] == elo + 30
    assert [w["week"] for w in plan["weeks"]] == [1, 2, 3, 4]
    assert {w["hours"] for w in plan["weeks"]} == {hours}


def test_the_plan_targets_the_measured_weaknesses():
    plan = training_plan(stats(matches=3, winRate=33, roundsWon=2, roundsLost=5, recentForm=["D", "D", "V"]))
    assert [f["title"] for f in plan["focus"]] == ["Volume de jeu", "Fondamentaux", "Défense et gestion des manches",
                                                   "Mental et régularité"]
    assert [f["title"] for f in training_plan(stats())["focus"]] == ["Passer au palier supérieur"]

"""Moteur de recommandation : règles explicables, sans service externe (mêmes entrées => même résultat)."""


def fit_score(stats: dict, org) -> dict:
    """Score 0-100 entre un joueur (stats d'un jeu) et une organisation, avec le détail de chaque critère."""
    # niveau : 40 points à la cible, -1 point par 2,5 ELO manquant
    level = max(0.0, min(40.0, 40 - max(0, org.target_elo - stats["elo"]) / 2.5))
    win = 25 * min(1.0, stats["winRate"] / org.min_win_rate) if org.min_win_rate else 25
    exp = 20 * min(1.0, stats["matches"] / org.min_matches) if org.min_matches else 20
    form = stats["recentForm"]
    momentum = 15 * (form.count("V") / len(form)) if form else 0
    parts = [
        {"label": "Niveau (ELO)", "points": round(level), "max": 40},
        {"label": "Taux de victoire", "points": round(win), "max": 25},
        {"label": "Expérience", "points": round(exp), "max": 20},
        {"label": "Forme récente", "points": round(momentum), "max": 15},
    ]
    score = sum(p["points"] for p in parts)
    verdict = "Excellent profil" if score >= 80 else "Bon profil" if score >= 60 else "À développer" if score >= 40 else "Pas encore prêt"
    return {"score": score, "verdict": verdict, "breakdown": parts}


def training_plan(stats: dict) -> dict:
    """Plan de 4 semaines construit à partir des points faibles mesurés."""
    focus = []
    lost, won = stats["roundsLost"], stats["roundsWon"]
    if stats["matches"] < 5:
        focus.append(("Volume de jeu", "Peu de matchs joués : les stats sont encore fragiles.",
                      "Jouer 3 matchs compétitifs et noter une erreur par match"))
    if stats["winRate"] < 50:
        focus.append(("Fondamentaux", f"Taux de victoire de {stats['winRate']} %.",
                      "30 min de mécaniques de base avant chaque session, puis revue d'une défaite"))
    if lost > won:
        focus.append(("Défense et gestion des manches", f"{lost} manches perdues pour {won} gagnées.",
                      "Scénarios « retard au score » : rejouer 5 fins de manche perdues"))
    if stats["recentForm"][:3].count("D") >= 2:
        focus.append(("Mental et régularité", "Au moins 2 défaites sur les 3 derniers matchs.",
                      "Routine d'avant-match de 10 min et pause après 2 défaites d'affilée"))
    if not focus:
        focus.append(("Passer au palier supérieur", "Aucune faiblesse marquée dans les statistiques.",
                      "Affronter des joueurs mieux classés et préparer chaque adversaire"))
    level = "avancé" if stats["elo"] >= 1040 else "intermédiaire" if stats["elo"] >= 1000 else "débutant"
    hours = {"débutant": 5, "intermédiaire": 7, "avancé": 10}[level]
    themes = ["Diagnostic et bases", "Travail des points faibles", "Mise en situation", "Matchs et bilan"]
    weeks = []
    for i, theme in enumerate(themes):
        main = focus[i % len(focus)]
        weeks.append({"week": i + 1, "theme": theme, "hours": hours, "sessions": [
            main[2],
            f"Revue vidéo de 2 matchs, avec attention sur : {main[0].lower()}",
            "2 matchs d'entraînement contre un joueur de niveau supérieur" if i >= 2 else "Entraînement ciblé de 45 min, 2 fois dans la semaine",
        ]})
    return {
        "level": level,
        "targetElo": stats["elo"] + 30,
        "focus": [{"title": t, "reason": r} for t, r, _ in focus],
        "weeks": weeks,
    }

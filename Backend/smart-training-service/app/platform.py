"""Lecture des statistiques d'un joueur dans la plateforme existante (endpoints publics de la gateway)."""
from datetime import date

import httpx
from fastapi import HTTPException

from .config import PLATFORM_URL


def _get(path: str, params: dict | None = None, token: str | None = None):
    headers = {"Authorization": f"Bearer {token}"} if token else None
    try:
        r = httpx.get(PLATFORM_URL + path, params=params, headers=headers, timeout=10)
    except httpx.HTTPError:
        raise HTTPException(503, "La plateforme de tournois est injoignable")
    if r.status_code == 404:
        raise HTTPException(404, "Joueur introuvable")
    if r.status_code != 200:
        raise HTTPException(502, f"La plateforme a répondu {r.status_code}")
    return r.json()


def search_players(q: str):
    page = _get("/api/players", {"q": q, "size": 20})
    return [{"id": p["id"], "displayName": p["displayName"]} for p in page["content"]]


def _rank(player_id: str, game_id: int):
    """Rang du joueur au classement du jeu (None au-delà des 200 premiers), et nombre de classés."""
    board = _get("/api/ratings", {"gameId": game_id, "limit": 200})
    position = next((i + 1 for i, r in enumerate(board) if r["playerId"] == player_id), None)
    return position, len(board)


def _streaks(results: list[bool]):
    """results : du plus ancien au plus récent. Renvoie (meilleure série de victoires, série en cours)."""
    best = run = 0
    for won in results:
        run = run + 1 if won else 0
        best = max(best, run)
    current = 0
    for won in reversed(results):
        if won != results[-1]:
            break
        current += 1
    return best, (f"{current} {'V' if results[-1] else 'D'}" if results else "—")


def _history(player_id: str, matches: list) -> list:
    """Les 20 derniers matchs terminés, vus du côté du joueur."""
    names = {t["id"]: t["name"] for t in _get("/api/tournaments", {"size": 100})["content"]}
    rows = []
    for m in sorted(matches, key=lambda m: m["id"], reverse=True)[:20]:
        first = m["firstPlayerId"] == player_id
        rows.append({
            "matchId": m["id"],
            "gameId": m["gameId"],
            "opponentId": m["secondPlayerId" if first else "firstPlayerId"],
            "opponent": m["secondPlayerName" if first else "firstPlayerName"],
            "score": m["firstPlayerScore" if first else "secondPlayerScore"],
            "opponentScore": m["secondPlayerScore" if first else "firstPlayerScore"],
            "won": m["winnerId"] == player_id,
            "tournament": names.get(m["tournamentId"], "Match amical") if m["tournamentId"] else "Match amical",
        })
    return rows


def checked_id(player_id: str) -> str:
    """L'identifiant va dans une adresse : on refuse tout ce qui n'est pas un identifiant simple."""
    if not player_id.replace("-", "").isalnum():
        raise HTTPException(404, "Joueur introuvable")
    return player_id


def player_streams(player_id: str) -> list:
    """Les 5 derniers directs du joueur (microservice Stream). Facultatif : liste vide si le Stream est arrêté."""
    try:
        items = _get("/api/streams", {"streamerId": player_id, "size": 5})["items"]
    except HTTPException:
        return []
    return [{"id": s["id"], "title": s["title"], "gameName": s["gameName"], "live": s["status"] == "LIVE",
             "startedAt": s["startedAt"]} for s in items if s["status"] in ("LIVE", "ENDED")]


def coaching_offers(player_id: str, game_id: int | None = None) -> list:
    """Pour chaque jeu du joueur (ou le jeu demandé), les 3 offres de coaching les moins chères. Facultatif : liste vide si le Coaching est arrêté."""
    games = [game_id] if game_id else [r["gameId"] for r in _get(f"/api/players/{player_id}").get("ratings") or []]
    try:
        offers = [o for o in _get("/api/coaching/offers") if o["gameId"] in games and o["coachId"] != player_id]
    except HTTPException:
        return []
    chosen = [o for g in games for o in sorted((o for o in offers if o["gameId"] == g), key=lambda o: o["price"])[:3]]
    names = {}
    for coach_id in {o["coachId"] for o in chosen}:
        try:
            names[coach_id] = _get(f"/api/players/{checked_id(coach_id)}")["displayName"]
        except HTTPException:
            names[coach_id] = "Coach"   # compte qui n'est jamais venu sur la plateforme de tournois
    return [{"id": o["id"], "gameId": o["gameId"], "title": o["title"], "level": o["level"], "price": o["price"],
             "durationMinutes": o["durationMinutes"], "coachId": o["coachId"], "coach": names[o["coachId"]]} for o in chosen]


def starting_point(player_id: str, game_id: int | None, token: str | None) -> dict:
    """Ce que la plateforme sait d'un joueur qui n'a pas encore joué : jeu, prochain tournoi, premier adversaire.

    token : celui du joueur lui-même ; la liste des tournois indique alors ceux où il est inscrit.
    """
    catalogue = {g["id"]: g for g in _get("/api/games") if g["active"]}
    if game_id is not None and game_id not in catalogue:
        raise HTTPException(404, "Jeu introuvable")
    wanted = {game_id} if game_id else set(catalogue)
    scheduled = [m for m in _get("/api/matches", {"playerId": player_id, "status": "SCHEDULED", "size": 20})["content"]
                 if m["gameId"] in wanted and m["firstPlayerId"] and m["secondPlayerId"]]
    tournaments = [t for t in _get("/api/tournaments", {"size": 100}, token)["content"] if t["gameId"] in wanted]
    today = date.today().isoformat()
    coming = [t for t in tournaments if t["status"] == "OPEN" and (t["startDate"] or today) >= today]
    match = min(scheduled, key=lambda m: m["scheduledAt"] or "9999", default=None)
    if match:
        event = next((t for t in tournaments if t["id"] == match["tournamentId"]), None)
        registered = True
    else:       # d'abord un tournoi où il est inscrit, sinon le prochain ouvert
        event = min(coming, key=lambda t: (not t["registered"], t["startDate"] or "9999"), default=None)
        registered = bool(event and event["registered"])
    game = catalogue[game_id or (match or event or {}).get("gameId") or min(catalogue)]
    opponent = None
    if match:
        side = "second" if match["firstPlayerId"] == player_id else "first"
        ratings = _get(f"/api/players/{checked_id(match[side + 'PlayerId'])}").get("ratings") or []
        r = next((r for r in ratings if r["gameId"] == game["id"] and r["matchesPlayed"]), None)
        opponent = {"name": match[side + "PlayerName"], "elo": r and r["elo"],
                    "winRate": r and round(100 * r["wins"] / r["matchesPlayed"])}
    return {"game": game, "opponent": opponent, "event": event and {
        "id": event["id"], "name": event["name"], "startDate": event["startDate"], "registered": registered}}


def player_stats(player_id: str) -> dict:
    profile = _get(f"/api/players/{checked_id(player_id)}")
    matches = _get("/api/matches", {"playerId": player_id, "status": "FINISHED", "size": 100})["content"]
    games = {}
    for r in profile.get("ratings") or []:
        g = r["gameId"]
        # résultats de ce jeu, du plus récent au plus ancien
        mine = sorted((m for m in matches if m["gameId"] == g), key=lambda m: m["id"], reverse=True)
        recent = [m["winnerId"] == player_id for m in mine[:5]]
        scored = conceded = 0
        for m in mine:
            first = m["firstPlayerId"] == player_id
            scored += (m["firstPlayerScore"] if first else m["secondPlayerScore"]) or 0
            conceded += (m["secondPlayerScore"] if first else m["firstPlayerScore"]) or 0
        played = r["matchesPlayed"]
        best, current = _streaks([m["winnerId"] == player_id for m in reversed(mine)])
        rank, ranked = _rank(player_id, g)
        games[g] = {
            "gameId": g,
            "elo": r["elo"],
            "matches": played,
            "wins": r["wins"],
            "losses": r["losses"],
            "winRate": round(100 * r["wins"] / played) if played else 0,
            "recentForm": ["V" if w else "D" for w in recent],
            "roundsWon": scored,
            "roundsLost": conceded,
            "rank": rank,
            "rankedPlayers": ranked,
            "bestStreak": best,
            "currentStreak": current,
        }
    played = sum(g["matches"] for g in games.values())
    wins = sum(g["wins"] for g in games.values())
    return {
        "playerId": player_id,
        "displayName": profile["displayName"],
        "username": profile.get("username"),
        "bio": profile.get("bio"),
        "memberSince": profile.get("memberSince"),
        "tournamentsJoined": profile.get("tournamentsJoined", 0),
        "totals": {"matches": played, "wins": wins, "losses": played - wins,
                   "winRate": round(100 * wins / played) if played else 0},
        "games": list(games.values()),
        "history": _history(player_id, matches),
    }

"""Plan de départ d'un joueur sans match : règles explicables, comme engine.py, à partir de ce que la plateforme
sait déjà (tournoi à venir, premier adversaire, club accessible) et de ce que le joueur déclare (niveau, heures)."""
from datetime import date, datetime

START_ELO = 1000        # note de départ donnée par rating-service
LEVELS = {"DEBUTANT": "débutant", "REGULIER": "joueur régulier", "COMPETITEUR": "compétiteur"}

# Quatre axes par jeu, du plus simple au plus avancé : (titre, pourquoi, exercice)
SKILLS = {
    "league-of-legends": [
        ("Récolte des sbires", "L'or régulier décide de la phase de voie.", "outil d'entraînement, derniers coups sur les sbires par séries de 10 min, sans sort"),
        ("Deux champions, une voie", "Moins de champions, plus de réflexes.", "jouer toujours les deux mêmes champions sur la même voie"),
        ("Vision et carte", "La plupart des morts évitables viennent d'un ennemi non vu.", "une balise de contrôle à chaque retour à la base, regard sur la mini-carte toutes les 5 s"),
        ("Vagues et objectifs", "Une vague bien placée donne le temps de prendre un dragon.", "pousser la vague avant chaque dragon ou héraut, puis noter ce qui a marché"),
    ],
    "valorant": [
        ("Placement du viseur", "Un viseur à hauteur de tête gagne le duel avant le tir.", "stand de tir, séries de 100 cibles, viseur toujours à hauteur de tête"),
        ("Arrêt avant le tir", "Tirer en bougeant rend les balles imprécises.", "se déplacer, s'arrêter, tirer une balle, au Vandal ou au Phantom"),
        ("Deux agents maîtrisés", "Connaître ses compétences libère l'attention pour le duel.", "partie personnalisée, trois placements d'utilitaire par site avec un seul agent"),
        ("Économie et annonces", "Une équipe qui achète ensemble gagne plus de manches.", "annoncer la position et les dégâts après chaque duel, décider l'achat à voix haute"),
    ],
    "counter-strike-2": [
        ("Précision", "Une première balle juste suffit souvent.", "match à mort, uniquement des tirs à la tête, sans regarder le score"),
        ("Contrôle du recul", "La rafale de l'AK-47 et de la M4 s'apprend par cœur.", "rafales complètes contre un mur, AK-47 puis M4"),
        ("Fumigènes utiles", "Un site se prend avec des grenades, pas seulement avec la visée.", "apprendre trois fumigènes sur une seule carte, seul sur un serveur"),
        ("Économie et reprises", "Savoir quand économiser évite trois manches perdues de suite.", "rejouer des reprises de site à 2 contre 2"),
    ],
    "rocket-league": [
        ("Contrôle de la balle", "Garder la balle proche donne le choix du tir.", "jeu libre, conduire la balle sans la perdre"),
        ("Tirs cadrés", "Un tir cadré oblige l'adversaire à défendre.", "pack d'entraînement de tirs, viser 7 réussites sur 10"),
        ("Rotation", "Deux joueurs sur la balle laissent le but vide.", "après chaque attaque, revenir par le second poteau"),
        ("Aériens", "La balle haute appartient à celui qui part le premier.", "entraînement aérien, séries de 20 départs rapides, puis viser le cadre"),
    ],
    "fortnite": [
        ("Visée et choix d'arme", "Le premier tir au fusil à pompe décide du combat proche.", "carte Créatif de visée, moitié courte distance, moitié longue distance"),
        ("Atterrissage fixe", "Connaître une zone donne un équipement régulier.", "atterrir au même endroit 5 parties de suite et chronométrer le ramassage"),
        ("Construction et édition", "Se protéger vite évite la moitié des dégâts.", "carte Créatif : mur, rampe, toit, puis édition, lentement puis plus vite"),
        ("Rotation vers la zone", "Arriver tôt donne la meilleure position.", "partir vers la zone suivante dès son annonce, noter la place finale"),
    ],
    "call-of-duty": [
        ("Visée et suivi", "Garder le viseur sur la cible compte plus que la vitesse.", "partie privée contre des bots, une seule arme"),
        ("Connaissance des cartes", "Savoir où l'ennemi réapparaît évite les tirs dans le dos.", "parcourir une carte seul et repérer trois positions fortes"),
        ("Jouer l'objectif", "Les manches se gagnent au point, pas au nombre d'éliminations.", "Point stratégique : compter ses secondes sur l'objectif"),
        ("Échanges en équipe", "Un allié éliminé doit être vengé tout de suite.", "rester à deux secondes d'un coéquipier pendant toute la partie"),
    ],
    "grand-theft-auto-v": [
        ("Course propre", "Un tour sans choc bat un tour rapide avec deux chocs.", "contre-la-montre, trois tours sans toucher un mur"),
        ("Freinage", "Freiner droit avant le virage garde l'adhérence.", "choisir un repère de freinage pour cinq virages du même circuit"),
        ("Trajectoire", "La bonne ligne se joue à la sortie du virage.", "refaire le même virage : large, corde, large"),
        ("Course en groupe", "Les places se perdent au départ et au premier virage.", "courses en ligne, objectif : passer le premier virage sans contact"),
    ],
    "ea-sports-fc-26": [
        ("Passes simples", "Garder la balle fatigue l'adversaire.", "match contre l'ordinateur, une ou deux touches de balle"),
        ("Défense", "Sortir un défenseur trop tôt ouvre le centre.", "défendre avec un milieu, sans tacler, pendant une mi-temps"),
        ("Finition", "Une occasion franche doit finir cadrée.", "arène d'entraînement, séries de 20 tirs croisés de chaque pied"),
        ("Plan de jeu", "Changer de tactique au bon moment renverse un match.", "préparer deux tactiques et passer de l'une à l'autre à la 60e minute"),
    ],
    "dota-2": [
        ("Derniers coups", "L'or de la voie donne le premier objet.", "salon d'entraînement, derniers coups et refus par séries de 10 min"),
        ("Deux héros, un rôle", "Un petit choix de héros accélère l'apprentissage.", "jouer toujours les deux mêmes héros au même poste"),
        ("Vision", "Une balise au bon endroit évite une embuscade.", "poser une balise d'observation avant chaque objectif"),
        ("Tours et Roshan", "Un combat gagné doit rapporter un objectif.", "après chaque combat gagné, prendre une tour ou Roshan"),
    ],
    "rainbow-six-siege": [
        ("Connaissance des cartes", "Savoir le nom des pièces rend les annonces utiles.", "parcourir une carte seul et nommer chaque pièce et chaque caméra"),
        ("Drones", "Entrer sans information coûte la manche.", "garder un drone en vie jusqu'à la dernière minute"),
        ("Deux attaquants, deux défenseurs", "Des opérateurs connus se jouent sans hésiter.", "terrain d'entraînement avec les quatre mêmes opérateurs"),
        ("Angles et renforts", "Un mur mal renforcé ouvre le site.", "préparer un site en 45 s, toujours dans le même ordre"),
    ],
}
GENERIC = [
    ("Commandes et réglages", "Des réglages stables créent des automatismes.", "fixer sa sensibilité et ses touches, puis ne plus y toucher"),
    ("Bases du jeu", "Les mêmes gestes reviennent dans chaque partie.", "un seul geste de base, répété lentement puis plus vite"),
    ("Lecture de la partie", "Comprendre avant d'agir évite les erreurs.", "annoncer à voix haute ce que l'adversaire va faire"),
    ("Décisions", "Un bon choix vaut mieux qu'un bon réflexe.", "noter trois décisions par partie et ce qu'il fallait faire"),
]
FIRST = {"DEBUTANT": 0, "REGULIER": 1, "COMPETITEUR": 2}      # premier axe travaillé
THEMES = ["Prendre de bonnes habitudes", "Répéter sous pression", "Jouer comme en tournoi", "Bilan et prochain palier"]


def _minutes(hours: int, share: float) -> int:
    return round(hours * 60 * share / 5) * 5


def starter_plan(game: dict, level: str, hours: int, event: dict | None = None, opponent: dict | None = None,
                 club=None, today: date | None = None) -> dict:
    """Même forme que engine.training_plan, plus « basis » : les raisons de chaque choix."""
    skills = SKILLS.get(game["slug"], GENERIC)
    chosen = [skills[(FIRST[level] + i) % len(skills)] for i in range(3)]
    day = datetime.fromisoformat(event["startDate"]).date() if event and event.get("startDate") else None
    days = (day - (today or date.today())).days if day else None
    match_week = days // 7 + 1 if event and event["registered"] and days is not None and 0 <= days < 28 else None
    if opponent and (days is None or days < 0):
        match_week = 1          # tirage fait, tournoi déjà commencé ou sans date : le match est pour bientôt

    basis = [f"Aucun match joué pour l'instant : le plan part du niveau que tu indiques ({LEVELS[level]}) et de {hours} h par semaine."]
    if event and event["registered"]:
        when = "" if days is None else " aujourd'hui" if days == 0 else " demain" if days == 1 else f" dans {days} jours" if days > 0 else ""
        basis.append(f"Tu es inscrit à « {event['name']} »{', qui commence' + when if when else ''}.")
    elif event:
        basis.append(f"Prochain tournoi ouvert sur ce jeu : « {event['name']} ».")
    if opponent:
        record = f"{opponent['elo']} ELO, {opponent['winRate']} % de victoires" if opponent["elo"] else "sans match classé lui non plus"
        basis.append(f"Ton premier adversaire est {opponent['name']} ({record}).")
    if club:
        basis.append(f"Club le plus accessible : {club.name}, à partir de {club.min_matches} match(s) et {club.min_win_rate} % de victoires.")

    weeks = []
    for i, theme in enumerate(THEMES):
        week, skill, second = i + 1, chosen[i % 3], chosen[(i + 1) % 3]
        if week == match_week:
            theme = f"Tournoi : {event['name']}" if event else "Ton premier match"
            sessions = [f"{_minutes(hours, .4)} min avant le jour J, en séances courtes : {skill[2]}",
                        "La veille : une partie courte, aucun réglage nouveau, tout s'arrête une heure avant de dormir",
                        "Le jour J : 20 min d'échauffement, puis une seule consigne en tête : " + skill[0].lower()]
            if opponent:
                sessions.append(f"Regarder le profil de {opponent['name']} et préparer une réponse à son point fort")
        else:
            review = "Revoir ton premier match de tournoi : trois bonnes décisions, une erreur à corriger" if match_week and week == match_week + 1 \
                else "revoir une partie et noter une seule erreur à corriger"
            sessions = [f"{_minutes(hours, .4)} min en séances courtes : {skill[2]}",
                        f"{_minutes(hours, .4)} min de parties, avec un seul objectif : {second[0].lower()}",
                        review if review[0] == "R" else f"{_minutes(hours, .2)} min : {review}"]
        weeks.append({"week": week, "theme": theme, "hours": hours, "sessions": sessions})
    return {
        "starter": True, "declaredLevel": level, "weeklyHours": hours,
        "level": LEVELS[level], "targetElo": START_ELO + 30,
        "basis": basis, "tournament": event,
        "focus": [{"title": t, "reason": r} for t, r, _ in chosen],
        "weeks": weeks,
    }

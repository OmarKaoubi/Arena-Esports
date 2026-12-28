#!/usr/bin/env bash
# Crée 8 vrais comptes joueurs dans Keycloak puis des tournois / matchs d'exemple via la Gateway.
# Prérequis : Keycloak (8180), Eureka, match-tournament-service et api-gateway démarrés. Nécessite curl et python3.
set -euo pipefail
KC=${KC:-http://localhost:8180}; GW=${GW:-http://localhost:8090}
KC_ADMIN=${KC_ADMIN:-admin}; KC_ADMIN_PASSWORD=${KC_ADMIN_PASSWORD:-admin}

jget() { python3 -c "import sys,json;d=json.load(sys.stdin);print($1)"; }
token() { curl -sf -d "client_id=esport-web&grant_type=password&username=$1&password=$2" \
  "$KC/realms/esport/protocol/openid-connect/token" | jget "d['access_token']"; }

# --- 1. comptes joueurs (mot de passe = nom d'utilisateur) --------------------------------------
ADMIN_TOKEN=$(curl -sf -d "client_id=admin-cli&grant_type=password&username=$KC_ADMIN&password=$KC_ADMIN_PASSWORD" \
  "$KC/realms/master/protocol/openid-connect/token" | jget "d['access_token']")
PLAYERS=(alice:Alice:Martin bruno:Bruno:Costa chloe:Chloe:Diaz dylan:Dylan:Evans emma:Emma:Fox farid:Farid:Gomez giulia:Giulia:Hart hugo:Hugo:Ito)
for p in "${PLAYERS[@]}"; do
  IFS=: read -r u first last <<<"$p"
  curl -s -o /dev/null -X POST "$KC/admin/realms/esport/users" -H "Authorization: Bearer $ADMIN_TOKEN" -H 'Content-Type: application/json' \
    -d "{\"username\":\"$u\",\"email\":\"$u@esport.local\",\"firstName\":\"$first\",\"lastName\":\"$last\",\"enabled\":true,\"emailVerified\":true,\"credentials\":[{\"type\":\"password\",\"value\":\"$u\",\"temporary\":false}]}"
done

# --- 2. chaque joueur se connecte (crée son profil) ----------------------------------------------
declare -A TOK
for p in "${PLAYERS[@]}"; do
  IFS=: read -r u _ _ <<<"$p"
  TOK[$u]=$(token "$u" "$u")
  curl -sf "$GW/api/me" -H "Authorization: Bearer ${TOK[$u]}" >/dev/null
done
ORG=$(token organizer organizer)

api()  { curl -sf -X "$1" "$GW$2" -H "Authorization: Bearer $3" -H 'Content-Type: application/json' ${4:+-d "$4"}; }
org()  { api "$1" "$2" "$ORG" "${3:-}"; }
tournament() { org POST /api/tournaments "{\"name\":\"$1\",\"gameId\":$2,\"startDate\":\"$3\",\"endDate\":\"$4\",\"maxParticipants\":$5}" | jget "d['id']"; }
join() { local t=$1; shift; for u in "$@"; do api POST "/api/tournaments/$t/register" "${TOK[$u]}" >/dev/null; done; }

SCORES=("3 1" "2 3" "3 0" "1 3" "3 2" "0 3")
play_round() { # $1 tournoi, $2 round, $3 = "all" (tout terminer) ou "keep-live" (le dernier match reste en direct)
  local ids; ids=$(org GET "/api/matches?tournamentId=$1&size=100" | jget "' '.join(str(m['id']) for m in reversed(d['content']) if m['round']==$2 and m['status']=='SCHEDULED')")
  local i=0 n; n=$(wc -w <<<"$ids")
  for m in $ids; do
    i=$((i+1)); org PUT "/api/matches/$m/start" >/dev/null
    if [ "$3" = keep-live ] && [ "$i" -eq "$n" ]; then continue; fi
    read -r a b <<<"${SCORES[$(( (m + i) % ${#SCORES[@]} ))]}"
    org PUT "/api/matches/$m/finish" "{\"firstPlayerScore\":$a,\"secondPlayerScore\":$b}" >/dev/null
  done
}

ALL8=(alice bruno chloe dylan emma farid giulia hugo)

# --- 3. Summer Open (jeu 1) : terminé (quarts, demies, finale) -----------------------------------
T=$(tournament "Summer Open" 1 "2026-07-10T18:00:00" "2026-07-11T22:00:00" 8); org PUT /api/tournaments/$T/open >/dev/null
join $T "${ALL8[@]}"; org POST /api/tournaments/$T/bracket >/dev/null
play_round $T 1 all; org POST /api/tournaments/$T/next-round >/dev/null
play_round $T 2 all; org POST /api/tournaments/$T/next-round >/dev/null
play_round $T 3 all; org PUT /api/tournaments/$T/finish >/dev/null

# --- 4. Winter Clash (jeu 1) : en cours, une demi-finale en direct ---------------------------------
T=$(tournament "Winter Clash" 1 "2026-12-20T18:00:00" "2026-12-21T22:00:00" 8); org PUT /api/tournaments/$T/open >/dev/null
join $T "${ALL8[@]}"; org POST /api/tournaments/$T/bracket >/dev/null
play_round $T 1 all; org POST /api/tournaments/$T/next-round >/dev/null
play_round $T 2 keep-live

# --- 5. Neon Rumble (jeu 2) : inscriptions ouvertes -------------------------------------------------
T=$(tournament "Neon Rumble" 2 "2027-01-15T19:00:00" "2027-01-16T23:00:00" 16); org PUT /api/tournaments/$T/open >/dev/null
join $T alice bruno chloe dylan emma

# --- 6. Night League (brouillon) et Rookie Cup (annulé) ---------------------------------------------
tournament "Night League" 3 "2027-02-05T20:00:00" "2027-02-06T23:00:00" 32 >/dev/null
T=$(tournament "Rookie Cup" 2 "2026-11-01T17:00:00" "2026-11-01T21:00:00" 4); org PUT /api/tournaments/$T/cancel >/dev/null
echo "Données d'exemple créées (8 joueurs : alice, bruno, chloe, dylan, emma, farid, giulia, hugo — mot de passe = identifiant)."

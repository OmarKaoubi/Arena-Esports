#!/usr/bin/env bash
# Remplit la plateforme avec des tournois / matchs d'exemple via la Gateway (nécessite Keycloak + gateway + service démarrés).
set -euo pipefail
KC=${KC:-http://localhost:8180}; GW=${GW:-http://localhost:8090}

TOKEN=$(curl -s -d "client_id=esport-web&grant_type=password&username=organizer&password=organizer" \
  "$KC/realms/esport/protocol/openid-connect/token" | python3 -c "import sys,json;print(json.load(sys.stdin)['access_token'])")

call() { # method path [json]
  curl -sf -X "$1" "$GW$2" -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' ${3:+-d "$3"}
}
id() { python3 -c "import sys,json;print(json.load(sys.stdin)['id'])"; }

tournament() { call POST /api/tournaments "{\"name\":\"$1\",\"gameId\":$2,\"startDate\":\"$3\",\"endDate\":\"$4\",\"maxParticipants\":$5}" | id; }
match()      { call POST /api/matches "{\"tournamentId\":$1,\"gameId\":$2,\"firstPlayerId\":$3,\"secondPlayerId\":$4,\"round\":$5}" | id; }
play()       { call PUT "/api/matches/$1/start" >/dev/null; call PUT "/api/matches/$1/finish" "{\"firstPlayerScore\":$2,\"secondPlayerScore\":$3}" >/dev/null; }

# --- Summer Open (jeu 1) : terminé ---
T=$(tournament "Summer Open" 1 "2026-07-10T18:00:00" "2026-07-11T22:00:00" 8); call PUT /api/tournaments/$T/open >/dev/null
play $(match $T 1 101 105 1) 3 1; play $(match $T 1 102 106 1) 2 3; play $(match $T 1 103 107 1) 3 0; play $(match $T 1 104 108 1) 1 3
play $(match $T 1 101 106 2) 3 2; play $(match $T 1 103 108 2) 3 1
play $(match $T 1 101 103 3) 2 3
call PUT /api/tournaments/$T/finish >/dev/null

# --- Spring Cup 2 (jeu 1) : en cours, un match en direct ---
T=$(tournament "Winter Clash" 1 "2026-12-20T18:00:00" "2026-12-21T22:00:00" 8); call PUT /api/tournaments/$T/open >/dev/null
play $(match $T 1 101 104 1) 2 1; play $(match $T 1 102 103 1) 0 3; play $(match $T 1 105 106 1) 3 2; play $(match $T 1 107 108 1) 1 3
play $(match $T 1 101 103 2) 3 1
M=$(match $T 1 105 108 2); call PUT /api/matches/$M/start >/dev/null
match $T 1 101 105 3 >/dev/null

# --- Neon Rumble (jeu 2) : ouvert ---
T=$(tournament "Neon Rumble" 2 "2027-01-15T19:00:00" "2027-01-16T23:00:00" 16); call PUT /api/tournaments/$T/open >/dev/null
match $T 2 201 202 1 >/dev/null; match $T 2 203 204 1 >/dev/null

# --- Night League (brouillon) et Rookie Cup (annulé) ---
tournament "Night League" 3 "2027-02-05T20:00:00" "2027-02-06T23:00:00" 32 >/dev/null
T=$(tournament "Rookie Cup" 2 "2026-11-01T17:00:00" "2026-11-01T21:00:00" 4); call PUT /api/tournaments/$T/cancel >/dev/null
echo "Données d'exemple créées."

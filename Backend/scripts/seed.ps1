# Cree 8 vrais comptes joueurs dans Keycloak puis des tournois / matchs d'exemple via la Gateway.
# Prerequis : Keycloak (8180), Eureka, match-tournament-service et api-gateway demarres.
# Lancer depuis la racine du projet :  .\scripts\seed.ps1
param(
    [string]$Kc = "http://localhost:8180",
    [string]$Gw = "http://localhost:8090",
    [string]$KcAdmin = "admin",
    [string]$KcAdminPassword = "admin"
)
$ErrorActionPreference = "Stop"

function Get-Token($user, $pass, $realm = "esport", $client = "esport-web") {
    (Invoke-RestMethod -Method Post -Uri "$Kc/realms/$realm/protocol/openid-connect/token" -Body @{
        client_id = $client; grant_type = "password"; username = $user; password = $pass
    }).access_token
}

function Invoke-Api($method, $path, $token, $body = $null) {
    $p = @{ Method = $method; Uri = "$Gw$path"; Headers = @{ Authorization = "Bearer $token" }; ContentType = "application/json" }
    if ($body) { $p.Body = ($body | ConvertTo-Json) }
    for ($i = 1; $i -le 5; $i++) {
        try { return Invoke-RestMethod @p }
        catch {
            # 503 = la gateway ne voit pas encore le service dans Eureka : on patiente
            if ($_.Exception.Response -and [int]$_.Exception.Response.StatusCode -eq 503 -and $i -lt 5) { Start-Sleep -Seconds 8 }
            else { throw }
        }
    }
}

# --- 1. comptes joueurs (mot de passe = nom d'utilisateur) ---------------------------------------
Write-Host "Creation des comptes Keycloak..."
$adminToken = Get-Token $KcAdmin $KcAdminPassword "master" "admin-cli"
$players = @(
    @("alice", "Alice", "Martin"), @("bruno", "Bruno", "Costa"), @("chloe", "Chloe", "Diaz"), @("dylan", "Dylan", "Evans"),
    @("emma", "Emma", "Fox"), @("farid", "Farid", "Gomez"), @("giulia", "Giulia", "Hart"), @("hugo", "Hugo", "Ito")
)
foreach ($pl in $players) {
    $u = $pl[0]
    $user = @{
        username = $u; email = "$u@esport.local"; firstName = $pl[1]; lastName = $pl[2]; enabled = $true; emailVerified = $true
        credentials = @(@{ type = "password"; value = $u; temporary = $false })
    }
    try {
        Invoke-RestMethod -Method Post -Uri "$Kc/admin/realms/esport/users" -Headers @{ Authorization = "Bearer $adminToken" } `
            -ContentType "application/json" -Body ($user | ConvertTo-Json -Depth 5) | Out-Null
    } catch {
        if ([int]$_.Exception.Response.StatusCode -ne 409) { throw }   # 409 = le compte existe deja
    }
}

# --- 2. chaque joueur se connecte (cree son profil dans le service) -------------------------------
Write-Host "Connexion des joueurs..."
$tok = @{}
foreach ($pl in $players) {
    $u = $pl[0]
    $tok[$u] = Get-Token $u $u
    Invoke-Api GET "/api/me" $tok[$u] | Out-Null
}
$org = Get-Token "organizer" "organizer"

function New-Tournament($name, $game, $start, $end, $max) {
    (Invoke-Api POST "/api/tournaments" $org @{ name = $name; gameId = $game; startDate = $start; endDate = $end; maxParticipants = $max }).id
}
function Join-Tournament($t, $users) {
    foreach ($u in $users) { Invoke-Api POST "/api/tournaments/$t/register" $tok[$u] | Out-Null }
}
$scores = @(@(3, 1), @(2, 3), @(3, 0), @(1, 3), @(3, 2), @(0, 3))
function Play-Round($t, $round, [bool]$keepLive = $false) {
    $page = Invoke-Api GET "/api/matches?tournamentId=$t&size=100" $org
    $ms = @($page.content | Where-Object { $_.round -eq $round -and $_.status -eq "SCHEDULED" } | Sort-Object id)
    $i = 0
    foreach ($m in $ms) {
        $i++
        Invoke-Api PUT "/api/matches/$($m.id)/start" $org | Out-Null
        if ($keepLive -and $i -eq $ms.Count) { continue }
        $s = $scores[($m.id + $i) % $scores.Count]
        Invoke-Api PUT "/api/matches/$($m.id)/finish" $org @{ firstPlayerScore = $s[0]; secondPlayerScore = $s[1] } | Out-Null
    }
}
$all8 = @("alice", "bruno", "chloe", "dylan", "emma", "farid", "giulia", "hugo")

# --- 3. Summer Open (jeu 1) : termine (quarts, demies, finale) ----------------------------------
Write-Host "Summer Open..."
$t = New-Tournament "Summer Open" 1 "2026-07-10T18:00:00" "2026-07-11T22:00:00" 8
Invoke-Api PUT "/api/tournaments/$t/open" $org | Out-Null
Join-Tournament $t $all8
Invoke-Api POST "/api/tournaments/$t/bracket" $org | Out-Null
Play-Round $t 1; Invoke-Api POST "/api/tournaments/$t/next-round" $org | Out-Null
Play-Round $t 2; Invoke-Api POST "/api/tournaments/$t/next-round" $org | Out-Null
Play-Round $t 3; Invoke-Api PUT "/api/tournaments/$t/finish" $org | Out-Null

# --- 4. Winter Clash (jeu 1) : en cours, une demi-finale en direct -------------------------------
Write-Host "Winter Clash..."
$t = New-Tournament "Winter Clash" 1 "2026-12-20T18:00:00" "2026-12-21T22:00:00" 8
Invoke-Api PUT "/api/tournaments/$t/open" $org | Out-Null
Join-Tournament $t $all8
Invoke-Api POST "/api/tournaments/$t/bracket" $org | Out-Null
Play-Round $t 1; Invoke-Api POST "/api/tournaments/$t/next-round" $org | Out-Null
Play-Round $t 2 $true

# --- 5. Neon Rumble (jeu 2) : inscriptions ouvertes ---------------------------------------------
Write-Host "Neon Rumble..."
$t = New-Tournament "Neon Rumble" 2 "2027-01-15T19:00:00" "2027-01-16T23:00:00" 16
Invoke-Api PUT "/api/tournaments/$t/open" $org | Out-Null
Join-Tournament $t @("alice", "bruno", "chloe", "dylan", "emma")

# --- 6. Night League (brouillon) et Rookie Cup (annule) -----------------------------------------
Write-Host "Night League / Rookie Cup..."
New-Tournament "Night League" 3 "2027-02-05T20:00:00" "2027-02-06T23:00:00" 32 | Out-Null
$t = New-Tournament "Rookie Cup" 2 "2026-11-01T17:00:00" "2026-11-01T21:00:00" 4
Invoke-Api PUT "/api/tournaments/$t/cancel" $org | Out-Null

Write-Host "Donnees d'exemple creees (joueurs : alice, bruno, chloe, dylan, emma, farid, giulia, hugo - mot de passe = identifiant)."

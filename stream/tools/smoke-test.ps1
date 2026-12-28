# Runs the main scenarios against a local STREAM-SERVICE. Usage: .\tools\smoke-test.ps1
$ErrorActionPreference = 'Stop'
$api = 'http://localhost:8085/api'
$kc  = 'http://localhost:8180/realms/gaming/protocol/openid-connect/token'

function Token($user) {
    (Invoke-RestMethod -Method Post -Uri $kc -Body @{
        grant_type = 'password'; client_id = 'gaming-angular'; username = $user; password = 'password'
    }).access_token
}
function Auth($user) { @{ Authorization = "Bearer $(Token $user)" } }
function Expect($code, $label, [scriptblock]$call) {
    try { & $call | Out-Null; $got = 'success' }
    catch { $got = [int]$_.Exception.Response.StatusCode }
    if ("$got" -eq "$code") { Write-Host "PASS  $label" -ForegroundColor Green }
    else { Write-Host "FAIL  $label (expected $code, got $got)" -ForegroundColor Red }
}

$p1 = Auth 'player1'; $p2 = Auth 'player2'; $adm = Auth 'admin1'
$body = @{ title = 'Smoke test'; gameCode = 'valorant'; gameName = 'Valorant'
           platform = 'TWITCH'; streamUrl = 'https://www.twitch.tv/twitch' } | ConvertTo-Json

$s = Invoke-RestMethod -Method Post -Uri "$api/streams" -Headers $p1 -ContentType 'application/json' -Body $body
Write-Host "Created stream $($s.id) with status $($s.status)"

Expect 401 'visitor cannot create' { Invoke-RestMethod -Method Post -Uri "$api/streams" -ContentType 'application/json' -Body $body }
Expect 403 'another player cannot start it' { Invoke-RestMethod -Method Post -Uri "$api/streams/$($s.id)/start" -Headers $p2 }
Expect 'success' 'owner starts' { Invoke-RestMethod -Method Post -Uri "$api/streams/$($s.id)/start" -Headers $p1 }
Expect 409 'second start refused' { Invoke-RestMethod -Method Post -Uri "$api/streams/$($s.id)/start" -Headers $p1 }

$v = Invoke-RestMethod -Method Post -Uri "$api/streams/$($s.id)/viewers/join" -Headers $p2
$v = Invoke-RestMethod -Method Post -Uri "$api/streams/$($s.id)/viewers/join" -Headers $p2
Write-Host "Viewers after joining twice: $($v.count) (expected 1)"
$v = Invoke-RestMethod -Method Post -Uri "$api/streams/$($s.id)/viewers/leave" -Headers $p2
Write-Host "Viewers after leaving: $($v.count) (expected 0)"

Expect 'success' 'owner stops' { Invoke-RestMethod -Method Post -Uri "$api/streams/$($s.id)/stop" -Headers $p1 }
$replay = @{ title = 'Full match'; replayUrl = 'https://www.twitch.tv/videos/123456789'
             platform = 'TWITCH'; durationSeconds = 3600 } | ConvertTo-Json
Expect 'success' 'owner adds replay' { Invoke-RestMethod -Method Post -Uri "$api/streams/$($s.id)/replays" -Headers $p1 -ContentType 'application/json' -Body $replay }
Expect 403 'player cannot use admin API' { Invoke-RestMethod -Uri "$api/admin/streams" -Headers $p1 }
Expect 'success' 'admin deletes stream' { Invoke-RestMethod -Method Delete -Uri "$api/admin/streams/$($s.id)" -Headers $adm }
Expect 404 'deleted stream is hidden' { Invoke-RestMethod -Uri "$api/streams/$($s.id)" }

Write-Host "Now check queue stream.debug.q at http://localhost:15672 (guest/guest): 2 messages."

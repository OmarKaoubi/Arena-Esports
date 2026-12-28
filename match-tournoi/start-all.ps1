# Demarre toute la plateforme dans Docker : Match & Tournament, Stream (Arena Live) et Smart Training.
#   .\start-all.ps1            demarre (ou redemarre) tout
#   .\start-all.ps1 -Build     recompile et reconstruit les images avant
#   .\start-all.ps1 -Stop      arrete tout, sans supprimer aucune donnee
# Prerequis : Docker Desktop et le MySQL local (port 3307). Avec -Build : Node 20 ou plus recent, et un JDK 21 ou plus recent.
param(
  [switch]$Build,
  [switch]$Stop,
  [string]$StreamDir = (Join-Path $PSScriptRoot '..\..\stream-platform\stream-platform'),
  [string]$SmartDir = (Join-Path $PSScriptRoot '..\smart-training')
)
$ErrorActionPreference = 'Stop'
$StreamDir = (Resolve-Path $StreamDir).Path
$SmartDir = (Resolve-Path $SmartDir).Path

function Invoke-Step([string]$Title, [string]$Dir, [scriptblock]$Command) {
  Write-Host "== $Title" -ForegroundColor Cyan
  Push-Location $Dir
  try { & $Command; if ($LASTEXITCODE -ne 0) { throw "Echec : $Title" } } finally { Pop-Location }
}
function Test-Port([int]$Port) {
  $c = New-Object Net.Sockets.TcpClient
  try { $c.Connect('127.0.0.1', $Port); $true } catch { $false } finally { $c.Dispose() }
}

$platform = @('-f', 'docker-compose.yml', '-f', 'docker-compose.apps.yml')
$stream   = @('-f', 'docker-compose.yml', '-f', 'docker-compose.platform.yml')
$apps     = @('rabbitmq', 'keycloak', 'eureka-server', 'match-tournament-service', 'rating-service', 'api-gateway', 'frontend')

if ($Stop) {
  Invoke-Step 'Arret de Smart Training' $SmartDir { docker compose stop }
  Invoke-Step 'Arret du Stream' $StreamDir { docker compose @stream stop }
  # "stop" et jamais "down" : les comptes Keycloak sont dans le conteneur
  Invoke-Step 'Arret de Match & Tournament' $PSScriptRoot { docker compose @platform stop }
  return
}

docker info --format '{{.ServerVersion}}' | Out-Null
if ($LASTEXITCODE -ne 0) { throw 'Docker Desktop n''est pas demarre.' }
if (-not (Test-Port 3307)) { throw 'Le MySQL local (port 3307) n''est pas demarre : les tournois et les comptes joueurs y sont.' }

if ($Build) {
  # JDK 21 ou plus recent : celui de JAVA_HOME, sinon le premier trouve sur la machine
  $isJdk = { param($dir) $dir -and (Test-Path "$dir\bin\javac.exe") -and (Get-Content "$dir\release" -ErrorAction SilentlyContinue | Where-Object { $_ -match '^JAVA_VERSION="(\d+)' -and [int]$Matches[1] -ge 21 }) }
  if (-not (& $isJdk $env:JAVA_HOME)) {
    $jdk = Get-ChildItem "$env:USERPROFILE\.jdks", "$env:ProgramFiles\Eclipse Adoptium", "$env:ProgramFiles\Java" -Directory -ErrorAction SilentlyContinue |
      Where-Object { & $isJdk $_.FullName } | Sort-Object { $_.Name -notmatch '21' } | Select-Object -First 1
    if (-not $jdk) { throw 'JDK 21 ou plus recent introuvable : installez-le ou renseignez JAVA_HOME.' }
    $env:JAVA_HOME = $jdk.FullName
    Write-Host "JDK utilise : $($jdk.FullName)"
  }
  foreach ($s in 'eureka-server', 'match-tournament-service', 'rating-service', 'api-gateway') {
    Invoke-Step "Compilation de $s" "$PSScriptRoot\$s" { .\mvnw.cmd -q -B -DskipTests package }
  }
  foreach ($f in "$PSScriptRoot\frontend", "$SmartDir\frontend") {
    Invoke-Step "Compilation de $f" $f { if (-not (Test-Path node_modules)) { npm ci }; npm run build }
  }
  Invoke-Step 'Images de Match & Tournament' $PSScriptRoot { docker compose @platform build eureka-server match-tournament-service rating-service api-gateway frontend }
  Invoke-Step 'Images du Stream' $StreamDir { docker compose @stream build stream-service stream-frontend }
  Invoke-Step 'Images de Smart Training' $SmartDir { docker compose build }
}

# Lance seul, le Stream a ses propres RabbitMQ, Keycloak... sur les memes ports : ceux de la plateforme les remplacent
Invoke-Step 'Liberation des ports partages' $StreamDir { docker compose stop rabbitmq keycloak eureka-server config-server }

Invoke-Step 'Match & Tournament' $PSScriptRoot { docker compose @platform up -d @apps }

Write-Host '== Connexion commune (Keycloak)' -ForegroundColor Cyan
$ready = $false
foreach ($i in 1..60) {
  try { Invoke-WebRequest -UseBasicParsing -TimeoutSec 3 'http://127.0.0.1:8180/realms/esport' | Out-Null; $ready = $true; break } catch { Start-Sleep 2 }
}
if (-not $ready) { throw 'Keycloak ne repond pas sur le port 8180.' }
Invoke-Step 'Client du site Stream' $PSScriptRoot {
  docker compose @platform cp keycloak/ensure-clients.sh keycloak:/tmp/ensure-clients.sh
  docker compose @platform exec -T keycloak sh /tmp/ensure-clients.sh
}

Invoke-Step 'Stream (Arena Live)' $StreamDir { docker compose @stream up -d stream-frontend }
Invoke-Step 'Smart Training' $SmartDir { docker compose up -d }

Write-Host '== Verification' -ForegroundColor Cyan
$checks = [ordered]@{
  'Match & Tournament' = 'http://127.0.0.1:4200/'
  'API gateway'        = 'http://127.0.0.1:8090/api/tournaments?size=1'
  'Stream via gateway' = 'http://127.0.0.1:8090/api/streams?size=1'
  'Arena Live'         = 'http://127.0.0.1:4300/'
  'Smart Training'     = 'http://127.0.0.1:3000/api/health'
}
$failed = 0
foreach ($name in $checks.Keys) {
  $ok = $false
  foreach ($i in 1..45) {
    try { Invoke-WebRequest -UseBasicParsing -TimeoutSec 5 $checks[$name] | Out-Null; $ok = $true; break } catch { Start-Sleep 2 }
  }
  if ($ok) { Write-Host "  OK     $name" -ForegroundColor Green } else { Write-Host "  ECHEC  $name ($($checks[$name]))" -ForegroundColor Red; $failed++ }
}
Write-Host ''
Write-Host 'Tournois et matchs : http://localhost:4200'
Write-Host 'Arena Live         : http://localhost:4300'
Write-Host 'Smart Training     : http://localhost:3000'
if ($failed) { exit 1 }

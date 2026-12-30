# Starts PostgreSQL, the API and the web app in the background. Logs go to .run/.
param([switch]$Rebuild)
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
$run = Join-Path $root '.run'
New-Item -ItemType Directory -Force $run | Out-Null
. (Join-Path $PSScriptRoot 'load-env.ps1')
& (Join-Path $PSScriptRoot 'local-db.ps1') start

$jar = Join-Path $root 'backend\target\sentinelx-backend.jar'
if ($Rebuild -or -not (Test-Path $jar)) {
    mvn -B -q -f (Join-Path $root 'backend\pom.xml') clean package
    if ($LASTEXITCODE -ne 0) { throw 'Backend build failed' }
}
$web = Join-Path $root 'frontend'
if ($Rebuild -or -not (Test-Path (Join-Path $web 'dist'))) {
    npm --prefix $web ci --no-audit --no-fund
    npm --prefix $web run build
    if ($LASTEXITCODE -ne 0) { throw 'Frontend build failed' }
}

$api = Start-Process java -ArgumentList '-jar', "`"$jar`"" -WorkingDirectory $root -WindowStyle Hidden -PassThru `
    -RedirectStandardOutput (Join-Path $run 'backend.log') -RedirectStandardError (Join-Path $run 'backend.err')
$api.Id | Set-Content (Join-Path $run 'backend.pid')
$ui = Start-Process node -ArgumentList 'node_modules\vite\bin\vite.js', 'preview' -WorkingDirectory $web -WindowStyle Hidden -PassThru `
    -RedirectStandardOutput (Join-Path $run 'frontend.log') -RedirectStandardError (Join-Path $run 'frontend.err')
$ui.Id | Set-Content (Join-Path $run 'frontend.pid')

foreach ($url in "http://localhost:$($env:SERVER_PORT)/actuator/health", 'http://localhost:5173') {
    $ready = $false
    foreach ($i in 1..60) {
        try { Invoke-WebRequest $url -UseBasicParsing -TimeoutSec 2 | Out-Null; $ready = $true; break } catch { Start-Sleep 2 }
    }
    if (-not $ready) { throw "$url did not become ready; see $run" }
}
Write-Host "Web app:  http://localhost:5173  (users: admin, analyst, investigator, auditor; password in .env)"
Write-Host "API docs: http://localhost:$($env:SERVER_PORT)/swagger-ui.html"

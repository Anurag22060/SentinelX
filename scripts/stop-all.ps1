# Stops only the processes started by start-all.ps1.
$root = Split-Path $PSScriptRoot -Parent
foreach ($name in 'backend', 'frontend') {
    $file = Join-Path $root ".run\$name.pid"
    if (Test-Path $file) {
        Stop-Process -Id (Get-Content $file) -ErrorAction SilentlyContinue
        Remove-Item $file
    }
}
if (Test-Path (Join-Path $root '.localdb\data')) { & (Join-Path $PSScriptRoot 'local-db.ps1') stop }

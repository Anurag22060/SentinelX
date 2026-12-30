# Creates .env with random secrets (only if it does not exist).
$root = Split-Path $PSScriptRoot -Parent
$envFile = Join-Path $root '.env'
if (Test-Path $envFile) { Write-Host ".env already exists"; return }
function New-Secret([int]$bytes) {
    $b = New-Object byte[] $bytes
    [System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b)
    ([Convert]::ToBase64String($b)) -replace '[+/=]', 'x'
}
$lines = Get-Content (Join-Path $root '.env.example') | ForEach-Object {
    if ($_ -eq 'DB_PASSWORD=') { "DB_PASSWORD=$(New-Secret 18)" }
    elseif ($_ -eq 'JWT_SECRET=') { "JWT_SECRET=$(New-Secret 48)" }
    elseif ($_ -eq 'SENTINELX_SEED_PASSWORD=') { "SENTINELX_SEED_PASSWORD=Sx!$(New-Secret 9)" }
    else { $_ }
}
[IO.File]::WriteAllLines($envFile, [string[]]$lines)
Write-Host "Created $envFile"

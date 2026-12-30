# Portable PostgreSQL for development without Docker or an admin install.
# Usage: .\scripts\local-db.ps1 start | stop | status
param([ValidateSet('start','stop','status')][string]$Action = 'start', [int]$Port = 5433)
$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
. (Join-Path $PSScriptRoot 'load-env.ps1')
$root = Split-Path $PSScriptRoot -Parent
$home_ = Join-Path $root '.localdb'
$pg = Join-Path $home_ 'pg'
$data = Join-Path $home_ 'data'
$version = '17.6.0'
$pgCtl = Join-Path $pg 'bin\pg_ctl.exe'

if ($Action -eq 'stop')   { & $pgCtl -D $data stop -m fast; return }
if ($Action -eq 'status') { & $pgCtl -D $data status; return }

if (-not (Test-Path $pgCtl)) {
    $dl = Join-Path $home_ 'download'
    New-Item -ItemType Directory -Force $dl, $pg | Out-Null
    $jar = Join-Path $dl 'pg.jar'
    $url = "https://repo1.maven.org/maven2/io/zonky/test/postgres/embedded-postgres-binaries-windows-amd64/$version/embedded-postgres-binaries-windows-amd64-$version.jar"
    Write-Host "Downloading PostgreSQL $version ..."
    Invoke-WebRequest $url -OutFile $jar -UseBasicParsing
    tar -xf $jar -C $dl
    tar -xf (Get-ChildItem $dl -Filter *.txz | Select-Object -First 1).FullName -C $pg
}
if (-not (Test-Path (Join-Path $data 'PG_VERSION'))) {
    $pwFile = Join-Path $home_ 'pw.txt'
    [IO.File]::WriteAllText($pwFile, $env:DB_PASSWORD)
    & (Join-Path $pg 'bin\initdb.exe') -D $data -U $env:DB_USERNAME --pwfile=$pwFile -A scram-sha-256 -E UTF8 | Out-Null
    Remove-Item $pwFile
    # The portable distribution has no psql, so create the database in single-user mode.
    $ErrorActionPreference = 'Continue' # postgres logs to stderr
    'create database sentinelx' | & (Join-Path $pg 'bin\postgres.exe') --single -D $data postgres 2>$null | Out-Null
    if ($LASTEXITCODE -ne 0) { throw 'Could not create the database' }
    $ErrorActionPreference = 'Stop'
}
& $pgCtl -D $data status | Out-Null
if ($LASTEXITCODE -ne 0) {
    $log = Join-Path $home_ 'postgres.log'
    # Wait only for pg_ctl itself: Start-Process -Wait would also wait for the server it spawns.
    $start = Start-Process $pgCtl -ArgumentList "-D `"$data`" -l `"$log`" -o `"-p $Port -h localhost`" -w start" -WindowStyle Hidden -PassThru
    $start.WaitForExit()
}
Write-Host "PostgreSQL listening on localhost:$Port (database: sentinelx)"

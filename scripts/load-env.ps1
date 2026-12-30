# Dot-source this to load .env into the current process.
$envFile = Join-Path (Split-Path $PSScriptRoot -Parent) '.env'
if (-not (Test-Path $envFile)) { & (Join-Path $PSScriptRoot 'init-env.ps1') }
Get-Content $envFile | Where-Object { $_ -match '^\s*[^#][^=]*=' } | ForEach-Object {
    $name, $value = $_ -split '=', 2
    [Environment]::SetEnvironmentVariable($name.Trim(), $value.Trim(), 'Process')
}

# Keep downloads and caches off the system drive: prefer E:, then D:.
$cacheDrive = 'E:\', 'D:\' | Where-Object { Test-Path $_ } | Select-Object -First 1
if ($cacheDrive) {
    $cache = Join-Path $cacheDrive 'DevCache'
    $env:MAVEN_ARGS = "-Dmaven.repo.local=$cache\m2"
    $env:SE_CACHE_PATH = "$cache\selenium"      # browser drivers
    $env:npm_config_cache = "$cache\npm"
}

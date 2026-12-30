# Builds (if needed) and runs the API with the settings in .env.
param([switch]$Rebuild)
. (Join-Path $PSScriptRoot 'load-env.ps1')
$root = Split-Path $PSScriptRoot -Parent
$jar = Join-Path $root 'backend\target\sentinelx-backend.jar'
if ($Rebuild -or -not (Test-Path $jar)) { mvn -B -q -f (Join-Path $root 'backend\pom.xml') clean package }
java -jar $jar

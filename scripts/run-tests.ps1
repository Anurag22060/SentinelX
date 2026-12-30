# Runs the automation against the running application, keeping caches off the system drive.
#   .\scripts\run-tests.ps1                 full regression
#   .\scripts\run-tests.ps1 -Suite smoke    smoke | api-smoke | ui-smoke | api | ui
#   .\scripts\run-tests.ps1 -Report         then open the Allure report
param([ValidateSet('', 'smoke', 'api-smoke', 'ui-smoke', 'api', 'ui')][string]$Suite = '', [switch]$Report)
. (Join-Path $PSScriptRoot 'load-env.ps1')
$pom = Join-Path (Split-Path $PSScriptRoot -Parent) 'sentinelx-automation\pom.xml'
$mvnArgs = @('-B', '-f', $pom, 'clean', 'verify')
if ($Suite) { $mvnArgs += "-P$Suite" }
mvn @mvnArgs
$result = $LASTEXITCODE
if ($Report) { mvn -f $pom allure:serve }
exit $result

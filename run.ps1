$ErrorActionPreference = 'Stop'

$projectRoot = $PSScriptRoot
$localMaven = Join-Path $projectRoot 'tools\maven\apache-maven-3.9.11\bin\mvn.cmd'

if (Test-Path $localMaven) {
    $mvn = $localMaven
} else {
    $mvn = 'mvn'
}

& $mvn '-DskipTests' 'package'
if ($LASTEXITCODE -ne 0) {
    exit $LASTEXITCODE
}

& $mvn '-Dexec.mainClass=com.digitalsignatureverification.App' 'exec:java'
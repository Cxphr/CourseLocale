$ErrorActionPreference = "Stop"
$libs = Join-Path $PSScriptRoot 'libs'
New-Item -ItemType Directory -Force $libs | Out-Null
$file = Join-Path $libs 'baritone-api-fabric-1.20.0.jar'
if (!(Test-Path -LiteralPath $file)) {
    Invoke-WebRequest -UseBasicParsing 'https://github.com/cabaletta/baritone/releases/download/v1.20.0/baritone-api-fabric-1.20.0.jar' -OutFile $file
}
if ((Get-FileHash -LiteralPath $file).Hash -ne '49adfc063cfbfd0b6f08e9d814359807baa2d1768c0d39d6c5968268547cbca6') {
    throw 'SHA-256 Baritone invalide'
}

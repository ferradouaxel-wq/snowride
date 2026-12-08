# Compile puis lance SnowRide en console.
# Usage : powershell -ExecutionPolicy Bypass -File lancer.ps1 [fichier de domaine]
param([string]$domaine = "domaine_exemple.txt")
Set-Location $PSScriptRoot
$sources = Get-ChildItem -Recurse src -Filter *.java | ForEach-Object FullName
javac --release 17 -encoding UTF-8 -d out\classes $sources
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
java -cp out\classes snowride.Main donnees $domaine

# Compile puis lance SnowRide en console, ou dans une fenêtre avec -fenetre.
# Usage : powershell -ExecutionPolicy Bypass -File lancer.ps1 [fichier de domaine] [-fenetre]
param([string]$domaine = "domaine_exemple.txt", [switch]$fenetre)
Set-Location $PSScriptRoot
$sources = Get-ChildItem -Recurse src -Filter *.java | ForEach-Object FullName
javac --release 17 -encoding UTF-8 -d out\classes $sources
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
$options = if ($fenetre) { "--fenetre" } else { @() }
java -cp out\classes snowride.Main donnees $domaine $options

# Compile le programme et les tests, puis lance tous les tests JUnit 5.
# Usage : powershell -ExecutionPolicy Bypass -File tester.ps1
# Résultats : affichage en arbre + rapports XML dans out\rapports-tests ; sorties console dans captures\
Set-Location $PSScriptRoot
$junit = "lib\junit-platform-console-standalone-1.11.4.jar"
$sources = Get-ChildItem -Recurse src -Filter *.java | ForEach-Object FullName
javac --release 17 -encoding UTF-8 -d out\classes $sources
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
$tests = Get-ChildItem -Recurse test -Filter *.java | ForEach-Object FullName
javac --release 17 -encoding UTF-8 -cp "out\classes;$junit" -d out\tests $tests
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
java "-Dstdout.encoding=UTF-8" -jar $junit execute --class-path "out\classes;out\tests" --scan-class-path out\tests `
    --details=tree --reports-dir out\rapports-tests
exit $LASTEXITCODE

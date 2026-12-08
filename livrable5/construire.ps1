# Construit le rendu final : Rendu5_Ferradou_Bourdin_Luigi.docx, .pdf et .zip (code, données, tests, dépôt Git)
# à partir de rendu_final.txt (réutilise le générateur et le gabarit du livrable 3).
# Le tableau de l'historique Git (!GITLOG) est recalculé à chaque construction.
# Usage : powershell -ExecutionPolicy Bypass -File livrable5\construire.ps1
$ErrorActionPreference = 'Stop'
$p = Split-Path -Parent $PSScriptRoot
$l3 = "$p\livrable3"; $l5 = "$p\livrable5"
$git = "C:\Program Files\Git\cmd\git.exe"
$nom = "Rendu5_Ferradou_Bourdin_Luigi"
$tmp = Join-Path $env:TEMP "snowride_l5_build"
Remove-Item $tmp -Recurse -Force -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force $tmp | Out-Null

# ---- historique Git -> tableau
$lignes = @("|| 11,13,18,58", "| Commit | Date | Auteur | Message")
$log = & $git -C $p -c i18n.logOutputEncoding=UTF-8 log --reverse --date=format:%d/%m/%Y "--format=%h;%ad;%an;%s"
foreach ($c in $log) { $f = $c.Split(';', 4); $lignes += "| $($f[0]) | $($f[1]) | $($f[2]) | $($f[3].Replace('|', '/'))" }
$auteurs = & $git -C $p shortlog -sn HEAD | ForEach-Object { $x = $_.Trim() -split "\s+", 2; "$($x[1]) : $($x[0]) commit(s)" }
$lignes += "Participation (nombre de commits) : " + ($auteurs -join " ; ") + "."
$src = [IO.File]::ReadAllText("$l5\rendu_final.txt", [Text.Encoding]::UTF8).Replace("!GITLOG", ($lignes -join "`n"))
[IO.File]::WriteAllText("$tmp\source.txt", $src, (New-Object Text.UTF8Encoding $false))

java "$l3\GenererDocx.java" "$tmp\source.txt" "$l3\gabarit\document.xml" "$l3\gabarit\document.xml.rels" $p $tmp
if ($LASTEXITCODE -ne 0) { throw "generation echouee" }
$x = New-Object System.Xml.XmlDocument; $x.Load("$tmp\document.xml")

$out = "$p\$nom.docx"
Copy-Item "$l3\gabarit\base.docx" $out -Force
Add-Type -AssemblyName System.IO.Compression, System.IO.Compression.FileSystem
$z = [System.IO.Compression.ZipFile]::Open($out, 'Update')
foreach ($e in 'word/document.xml', 'word/_rels/document.xml.rels', 'word/media/image1.png', 'word/media/image3.png') { $en = $z.GetEntry($e); if ($en) { $en.Delete() } }
[System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile($z, "$tmp\document.xml", 'word/document.xml', 'Optimal') | Out-Null
[System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile($z, "$tmp\document.xml.rels", 'word/_rels/document.xml.rels', 'Optimal') | Out-Null
Get-ChildItem "$tmp\media" | ForEach-Object { [System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile($z, $_.FullName, "word/media/$($_.Name)", 'Optimal') | Out-Null }
$old2 = 'Livrable 2 · modèle conceptuel'; $new2 = 'Rendu final · programme, tests et bilan'
$old3 = 'Livrable 2 : modèle conceptuel'; $new3 = 'Rendu final : programme, tests et bilan'
foreach ($e in @($z.Entries | Where-Object { $_.FullName -match '^word/footer\d+\.xml$|^docProps/core\.xml$' })) {
  $sr = New-Object IO.StreamReader($e.Open(), [Text.Encoding]::UTF8); $t = $sr.ReadToEnd(); $sr.Close()
  $t2 = $t.Replace($old2, $new2).Replace($old3, $new3)
  if ($t2 -ne $t) { $n = $e.FullName; $e.Delete(); $ne = $z.CreateEntry($n); $sw = New-Object IO.StreamWriter($ne.Open(), (New-Object Text.UTF8Encoding $false)); $sw.Write($t2); $sw.Close() }
}
$z.Dispose()

$w = New-Object -ComObject Word.Application; $w.Visible = $false; $w.DisplayAlerts = 0
try {
  $d = $w.Documents.Open($out, $false, $true, $false)
  "mots : " + $d.ComputeStatistics(0)
  $d.ExportAsFixedFormat("$p\$nom.pdf", 17); $d.Close($false)
} finally { $w.Quit() }
$pages = ([regex]::Matches([IO.File]::ReadAllText("$p\$nom.pdf", [Text.Encoding]::GetEncoding(28591)), '/Type\s*/Page[^s]')).Count
"pages du PDF : $pages"

# ---- archive à déposer : rapport, code, données, tests, dépôt Git
$zip = "$p\$nom.zip"
Remove-Item $zip -ErrorAction SilentlyContinue
$elements = "$nom.pdf", "src", "test", "donnees", "lib", "captures", "lancer.ps1", "tester.ps1", "pom.xml", "LISEZMOI.md", ".gitignore", ".git"
$zz = [System.IO.Compression.ZipFile]::Open($zip, 'Create')
foreach ($el in $elements) {
  $full = Join-Path $p $el
  if (Test-Path $full -PathType Container) {
    Get-ChildItem $full -Recurse -File -Force | ForEach-Object {
      $rel = $_.FullName.Substring($p.Length + 1).Replace('\', '/')
      [System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zz, $_.FullName, $rel, 'Optimal') | Out-Null }
  } else { [System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zz, $full, $el, 'Optimal') | Out-Null }
}
$zz.Dispose()
"ok : $out ; $zip"

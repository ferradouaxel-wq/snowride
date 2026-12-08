# Construit Rendu4_Ferradou_Bourdin_Luigi.docx et .pdf a partir de livrable4.txt
# (reutilise le generateur et le gabarit du livrable 3)
# Usage : powershell -ExecutionPolicy Bypass -File livrable4\construire.ps1
$ErrorActionPreference = 'Stop'
$p = Split-Path -Parent $PSScriptRoot
$l3 = "$p\livrable3"; $l4 = "$p\livrable4"
$tmp = Join-Path $env:TEMP "snowride_l4_build"
Remove-Item $tmp -Recurse -Force -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force $tmp | Out-Null

java "$l3\GenererDocx.java" "$l4\livrable4.txt" "$l3\gabarit\document.xml" "$l3\gabarit\document.xml.rels" "$p\diagrammes" $tmp
if ($LASTEXITCODE -ne 0) { throw "generation echouee" }
$x = New-Object System.Xml.XmlDocument; $x.Load("$tmp\document.xml")

$out = "$p\Rendu4_Ferradou_Bourdin_Luigi.docx"
Copy-Item "$l3\gabarit\base.docx" $out -Force
Add-Type -AssemblyName System.IO.Compression, System.IO.Compression.FileSystem
$z = [System.IO.Compression.ZipFile]::Open($out, 'Update')
foreach ($e in 'word/document.xml', 'word/_rels/document.xml.rels', 'word/media/image1.png', 'word/media/image3.png') { $en = $z.GetEntry($e); if ($en) { $en.Delete() } }
[System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile($z, "$tmp\document.xml", 'word/document.xml', 'Optimal') | Out-Null
[System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile($z, "$tmp\document.xml.rels", 'word/_rels/document.xml.rels', 'Optimal') | Out-Null
Get-ChildItem "$tmp\media" | ForEach-Object { [System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile($z, $_.FullName, "word/media/$($_.Name)", 'Optimal') | Out-Null }
$old2 = 'Livrable 2 ' + [char]0x00B7 + ' mod' + [char]0x00E8 + 'le conceptuel'
$new2 = 'Livrable 4 ' + [char]0x00B7 + ' jeux de donn' + [char]0x00E9 + 'es et plan de tests'
$old3 = 'Livrable 2 : mod' + [char]0x00E8 + 'le conceptuel'
$new3 = 'Livrable 4 : jeux de donn' + [char]0x00E9 + 'es et plan de tests'
foreach ($e in @($z.Entries | Where-Object { $_.FullName -match '^word/footer\d+\.xml$|^docProps/core\.xml$' })) {
  $sr = New-Object IO.StreamReader($e.Open(), [Text.Encoding]::UTF8); $t = $sr.ReadToEnd(); $sr.Close()
  $t2 = $t.Replace($old2, $new2).Replace($old3, $new3)
  if ($t2 -ne $t) { $name = $e.FullName; $e.Delete(); $ne = $z.CreateEntry($name); $sw = New-Object IO.StreamWriter($ne.Open(), (New-Object Text.UTF8Encoding $false)); $sw.Write($t2); $sw.Close() }
}
$z.Dispose()

$w = New-Object -ComObject Word.Application; $w.Visible = $false; $w.DisplayAlerts = 0
try {
  $d = $w.Documents.Open($out, $false, $true, $false)
  "pages : " + $d.ComputeStatistics(2) + " | mots : " + $d.ComputeStatistics(0)
  $d.ExportAsFixedFormat("$p\Rendu4_Ferradou_Bourdin_Luigi.pdf", 17); $d.Close($false)
} finally { $w.Quit() }
"ok : $out"

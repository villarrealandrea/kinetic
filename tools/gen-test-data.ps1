$ErrorActionPreference = "Stop"
$root = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
if (-not (Test-Path "$root\test-data")) { New-Item -ItemType Directory -Path "$root\test-data" | Out-Null }
$lorem = Get-Content "$PSScriptRoot\lorem-paragraph.txt" -Raw -Encoding UTF8
1..10 | ForEach-Object {
  $n = $_
  $body = ($lorem * 3)
  $content = "Document $n title.`r`n`r`n" + $body + "`r`n`r`nClosing remarks for document $n."
  [IO.File]::WriteAllText("$root\test-data\doc$n.txt", $content, [Text.UTF8Encoding]::new($false))
}
Write-Host "Generated test-data doc1..doc10"

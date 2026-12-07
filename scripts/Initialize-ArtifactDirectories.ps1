. "$PSScriptRoot/Common.ps1"
foreach($name in @('releases','research-evidence','development-evidence','staging','manuscript-packages')){
    New-Item -ItemType Directory -Path (Join-Path $ProjectRoot "temp/$name") -Force | Out-Null
}
Write-Host '[PASS] Artifact directories ready' -ForegroundColor Green

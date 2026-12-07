. "$PSScriptRoot/Common.ps1"
Push-Location $ProjectRoot
try {
 & "$PSScriptRoot/Test-Publication.ps1"
 & "$PSScriptRoot/Run-FinalSuite.ps1" -Manuscript P1-C
 & "$PSScriptRoot/Run-FinalSuite.ps1" -Manuscript P2-C
 $config=Join-Path $ProjectRoot ('temp/staging/final-smoke-'+(New-RunId)+'.properties')
 @'
family=residential
sizes=4,16
seeds=11
intensities=1
methods=path-hybrid
'@ | Set-Content -LiteralPath $config -Encoding ASCII
 & "$PSScriptRoot/Run-ResearchCampaign.ps1" -Configuration $config
 Write-Host '[PASS] Final integration development checks; P1-C coverage remains partial' -ForegroundColor Green
} finally {Pop-Location}

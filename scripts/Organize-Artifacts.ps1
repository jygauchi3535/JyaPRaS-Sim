# JyaPRaS-Sim
# Developed by Prof. Dr. Bishnu Prasad Gautam
# Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
# Project: Jyaguchi Research Ecosystem
# https://github.com/jygauchi3535/JyaPRaS-Sim
param([switch]$Apply)
. "$PSScriptRoot/Common.ps1"
& "$PSScriptRoot/Initialize-ArtifactDirectories.ps1"
$TempRoot=Join-Path $ProjectRoot 'temp'
foreach($f in @(Get-ChildItem -LiteralPath $TempRoot -File -Filter '*.zip')){
    $category=switch -Wildcard ($f.Name){
        'JyaPRaS-Research-Evidence-*' {'research-evidence';break}
        '*development-evidence.zip' {'development-evidence';break}
        'JyaPRaS-Sim_SIM-*' {'releases';break}
        default {$null}
    }
    if(!$category){Write-Host "Unclassified: $($f.Name)";continue}
    $destination=Join-Path $TempRoot "$category/$($f.Name)"
    if(Test-Path -LiteralPath $destination){Write-Warning "Existing destination, skipped: $destination";continue}
    if($Apply){Move-Item -LiteralPath $f.FullName -Destination $destination;Write-Host "[MOVED] $($f.Name) -> $category"}
    else{Write-Host "[PREVIEW] $($f.Name) -> $category"}
}
# Existing stage directories are intentionally not moved automatically; they may be in use.
if(!$Apply){Write-Host 'Preview only. Run with -Apply to move the listed ZIP files.'}

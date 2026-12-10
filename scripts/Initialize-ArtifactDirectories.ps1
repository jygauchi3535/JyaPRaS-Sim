# JyaPRaS-Sim
# Developed by Prof. Dr. Bishnu Prasad Gautam
# Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
# Project: Jyaguchi Research Ecosystem
# https://github.com/jygauchi3535/JyaPRaS-Sim
. "$PSScriptRoot/Common.ps1"
foreach($name in @('releases','research-evidence','development-evidence','staging','manuscript-packages')){
    New-Item -ItemType Directory -Path (Join-Path $ProjectRoot "temp/$name") -Force | Out-Null
}
Write-Host '[PASS] Artifact directories ready' -ForegroundColor Green

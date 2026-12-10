# JyaPRaS-Sim
# Developed by Prof. Dr. Bishnu Prasad Gautam
# Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
# Project: Jyaguchi Research Ecosystem
# https://github.com/jygauchi3535/JyaPRaS-Sim
param([string]$SiblingRoot)
. "$PSScriptRoot/Common.ps1"
if (-not $SiblingRoot) { $SiblingRoot = Join-Path (Split-Path -Parent $ProjectRoot) 'JyaENe' }
Write-Output "Project root: $ProjectRoot"
Get-ChildItem -LiteralPath $ProjectRoot -Force | Select-Object Name,Mode
foreach ($name in @('java','javac','gradle','git','python')) {
    $cmd = Get-Command $name -ErrorAction SilentlyContinue
    if ($cmd) { Write-Output "$name : $($cmd.Source)" } else { Write-Output "$name : NOT FOUND" }
}
if (Test-Path -LiteralPath $SiblingRoot) {
    Write-Output "Potential prior simulator files in $SiblingRoot (name-based search only):"
    Get-ChildItem -LiteralPath $SiblingRoot -Recurse -Force -ErrorAction SilentlyContinue | Where-Object { $_.Name -match 'JyaPRaS|SIM-M00|Simulator.Sync' } | Select-Object -ExpandProperty FullName
} else { Write-Output 'Sibling JyaENe not found' }

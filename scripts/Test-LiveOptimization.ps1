# JyaPRaS-Sim
# Developed by Prof. Dr. Bishnu Prasad Gautam
# Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
# Project: Jyaguchi Research Ecosystem
# https://github.com/jygauchi3535/JyaPRaS-Sim
. "$PSScriptRoot/Common.ps1"
Push-Location $ProjectRoot
try {
 & "$PSScriptRoot/Test-ElectricalExperiments.ps1"
 $classes=Join-Path $ProjectRoot 'build/classes/java/main'
 & java -cp $classes org.jyapras.sim.electrical.LiveOptimizationCheck $ProjectRoot
 if($LASTEXITCODE -ne 0){throw 'Live optimization checks failed'}
 Write-Host '[PASS] Live optimization and prior regression validation'
} finally {Pop-Location}

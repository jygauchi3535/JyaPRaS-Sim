# JyaPRaS-Sim
# Developed by Prof. Dr. Bishnu Prasad Gautam
# Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
# Project: Jyaguchi Research Ecosystem
# https://github.com/jygauchi3535/JyaPRaS-Sim
. "$PSScriptRoot/Common.ps1"
Push-Location $ProjectRoot
try {
 & "$PSScriptRoot/Test-FinalSuite.ps1"
 $dir=Join-Path $ProjectRoot ('evidence/Development/SIM-RC1/'+(New-RunId))
 New-Item -ItemType Directory -Force -Path $dir | Out-Null
 $classes=Join-Path $ProjectRoot 'build/classes/java/main'
 & java -cp $classes org.jyapras.sim.electrical.ExclusiveVerifierCheck $ProjectRoot
 if($LASTEXITCODE -ne 0){throw 'Exclusive verification checks failed'}
 & java -cp $classes org.jyapras.sim.topology.ReleaseCandidateCheck $dir
 if($LASTEXITCODE -ne 0){throw 'RC1 checks failed'}
 Write-Fingerprints (Join-Path $dir 'source-fingerprints.csv')
 Write-Host "[PASS] RC1 development validation; not software freeze acceptance. Evidence: $dir" -ForegroundColor Green
} finally {Pop-Location}

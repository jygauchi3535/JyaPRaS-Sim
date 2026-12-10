# JyaPRaS-Sim
# Developed by Prof. Dr. Bishnu Prasad Gautam
# Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
# Project: Jyaguchi Research Ecosystem
# https://github.com/jygauchi3535/JyaPRaS-Sim
. "$PSScriptRoot/Common.ps1"
Push-Location $ProjectRoot
try {
    & gradle --no-daemon classes
    if($LASTEXITCODE -ne 0){throw 'Compilation failed'}
    & java -cp (Join-Path $ProjectRoot 'build/classes/java/main') org.jyapras.sim.topology.TopologyCheck
    if($LASTEXITCODE -ne 0){throw 'Topology analysis failed'}
} finally { Pop-Location }

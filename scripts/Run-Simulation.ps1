. "$PSScriptRoot/Common.ps1"
Push-Location $ProjectRoot
try {
    & gradle --no-daemon classes
    if($LASTEXITCODE -ne 0){throw 'Compilation failed'}
    & java -cp (Join-Path $ProjectRoot 'build/classes/java/main') org.jyapras.sim.topology.TopologyCheck
    if($LASTEXITCODE -ne 0){throw 'Topology analysis failed'}
} finally { Pop-Location }

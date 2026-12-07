. "$PSScriptRoot/Common.ps1"
Push-Location $ProjectRoot
try {
 & "$PSScriptRoot/Test-OptimizationTools.ps1"
 $classes=Join-Path $ProjectRoot 'build/classes/java/main'
 & java -cp $classes org.jyapras.sim.electrical.ElectricalExperimentsCheck $ProjectRoot
 if($LASTEXITCODE -ne 0){throw 'Electrical experiments failed'}
 Write-Host '[PASS] Electrical experiment checks and previous optimization validation'
} finally {Pop-Location}

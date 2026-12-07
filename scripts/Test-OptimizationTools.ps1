. "$PSScriptRoot/Common.ps1"
Push-Location $ProjectRoot
try {
 & "$PSScriptRoot/Test-Admission.ps1"
 $classes=Join-Path $ProjectRoot 'build/classes/java/main'
 foreach($mode in @('compare','gp','random')) {
  & java -cp $classes org.jyapras.sim.topology.OptimizationRunner $ProjectRoot $mode
  if($LASTEXITCODE -ne 0){throw "Optimization suite failed: $mode"}
 }
 & gradle --no-daemon -p studio compileJava
 if($LASTEXITCODE -ne 0){throw 'JavaFX compilation failed'}
 Write-Host '[PASS] Optimization suites and JavaFX compilation'
} finally {Pop-Location}

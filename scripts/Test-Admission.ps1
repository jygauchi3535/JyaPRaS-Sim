# JyaPRaS-Sim
# Developed by Prof. Dr. Bishnu Prasad Gautam
# Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
# Project: Jyaguchi Research Ecosystem
# https://github.com/jygauchi3535/JyaPRaS-Sim
. "$PSScriptRoot/Common.ps1"
$ErrorActionPreference='Stop'
$id=New-RunId
$dest=Join-Path $ProjectRoot "evidence/P1-C/SIM-M05/$id"
New-Item -ItemType Directory -Path $dest -Force | Out-Null
Start-Transcript -Path (Join-Path $dest 'test.log') | Out-Null
try {
 Push-Location $ProjectRoot
 try {
  Write-Fingerprints (Join-Path $dest 'source-fingerprints.csv')
  & git rev-parse HEAD; if($LASTEXITCODE -ne 0){throw 'Git unavailable'}
  & git status --short
  & java -version; if($LASTEXITCODE -ne 0){throw 'Java unavailable'}
  & python -c 'from scipy.optimize import milp; assert callable(milp)'; if($LASTEXITCODE -ne 0){throw 'Python SciPy MILP unavailable'}
  & gradle --no-daemon clean test; if($LASTEXITCODE -ne 0){throw 'Gradle regression failed'}
  $classes=Join-Path $ProjectRoot 'build/classes/java/main'
  foreach($c in @('model.ModelCheck','topology.TopologyCheck','topology.PreviewCheck','topology.CatalogCheck','electrical.ElectricalCheck','electrical.GraphBridgeCheck','electrical.WorkspaceSyncCheck','electrical.ControlCheck','electrical.SwitchControlCheck','electrical.SharedDeliveryCheck')) {
   & java -cp $classes "org.jyapras.sim.$c"; if($LASTEXITCODE -ne 0){throw "Regression failed: $c"}
  }
  $results=Join-Path $dest 'experiments'
  & java -cp $classes org.jyapras.sim.topology.AdmissionExperiment $results; if($LASTEXITCODE -ne 0){throw 'Fixture export failed'}
  & python (Join-Path $PSScriptRoot 'AdmissionMILP.py') $results; if($LASTEXITCODE -ne 0){throw 'MILP or verification failed'}
  Get-Content -LiteralPath (Join-Path $results 'summary.csv')
  'PASS: 48 fixture runs verified; not full E01-E09 suite' | Set-Content -LiteralPath (Join-Path $dest 'SUCCESS.txt')
 } finally {Pop-Location}
} catch { $_ | Out-String | Set-Content -LiteralPath (Join-Path $dest 'FAILURE.txt'); throw }
finally { Stop-Transcript | Out-Null; Write-Output "Evidence: $dest" }

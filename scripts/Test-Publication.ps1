# JyaPRaS-Sim
# Developed by Prof. Dr. Bishnu Prasad Gautam
# Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
# Project: Jyaguchi Research Ecosystem
# https://github.com/jygauchi3535/JyaPRaS-Sim
. "$PSScriptRoot/Common.ps1"
Push-Location $ProjectRoot
try {
 $dir=Join-Path $ProjectRoot ('evidence/Development/SIM-M09-PUBLICATION/'+(New-RunId))
 New-Item -ItemType Directory -Force -Path $dir | Out-Null
 Start-Transcript -LiteralPath (Join-Path $dir 'test.log') | Out-Null
 try {
  & gradle --no-daemon clean test
  if($LASTEXITCODE -ne 0){throw 'Gradle regression failed'}
  $classes=Join-Path $ProjectRoot 'build/classes/java/main'
  foreach($c in @('model.ModelCheck','topology.TopologyCheck','topology.PreviewCheck','topology.CatalogCheck','electrical.ElectricalCheck','electrical.GraphBridgeCheck','electrical.WorkspaceSyncCheck','electrical.ControlCheck','electrical.SwitchControlCheck','electrical.SharedDeliveryCheck')) {
   & java -cp $classes "org.jyapras.sim.$c"
   if($LASTEXITCODE -ne 0){throw "Regression failed: $c"}
  }
  foreach($c in @('ElectricalExperimentsCheck','LiveOptimizationCheck')) {
   & java -cp $classes "org.jyapras.sim.electrical.$c" $ProjectRoot
   if($LASTEXITCODE -ne 0){throw "Regression failed: $c"}
  }
  & java -cp $classes org.jyapras.sim.electrical.IntegratedOptimizationCheck $ProjectRoot
  if($LASTEXITCODE -ne 0){throw 'Integrated optimization checks failed'}
  & java -cp $classes org.jyapras.sim.electrical.AdvancedOptimizationCheck $ProjectRoot
  if($LASTEXITCODE -ne 0){throw 'Advanced optimization checks failed'}
  & java -cp $classes org.jyapras.sim.electrical.ResearchCampaignCheck $ProjectRoot
  if($LASTEXITCODE -ne 0){throw 'Research campaign checks failed'}
  & gradle --no-daemon -p studio compileJava
  if($LASTEXITCODE -ne 0){throw 'JavaFX compile failed'}
  $config=Join-Path $dir 'smoke.properties'
  @'
family=residential
sizes=4
seeds=11
intensities=1
methods=greedy,gp,hybrid
'@ | Set-Content -LiteralPath $config -Encoding ASCII
  $result=@(& java -cp $classes org.jyapras.sim.electrical.ResearchCampaign $ProjectRoot $config development)
  $result | Write-Output
  if($LASTEXITCODE -ne 0){throw 'GP/Hybrid campaign smoke failed'}
  $line=$result | Where-Object {$_ -like 'Evidence: *'} | Select-Object -Last 1
  if(!$line){throw 'Missing campaign evidence path'}
  $run=Split-Path -Parent $line.Substring(10)
  & python (Join-Path $PSScriptRoot 'Test-PublicationPackage.py') $ProjectRoot $run
  if($LASTEXITCODE -ne 0){throw 'Publication packaging checks failed'}
  Write-Fingerprints (Join-Path $dir 'source-fingerprints.csv')
  'PASS: development smoke checks and JavaFX compilation; not formal manuscript experiments' | Set-Content -LiteralPath (Join-Path $dir 'SUCCESS.txt')
  Write-Host '[PASS] Publication development validation' -ForegroundColor Green
 } catch { $_ | Out-String | Set-Content -LiteralPath (Join-Path $dir 'FAILURE.txt');throw }
 finally {Stop-Transcript | Out-Null;Write-Host "Development validation: $dir"}
} finally {Pop-Location}

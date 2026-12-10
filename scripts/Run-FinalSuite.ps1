# JyaPRaS-Sim
# Developed by Prof. Dr. Bishnu Prasad Gautam
# Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
# Project: Jyaguchi Research Ecosystem
# https://github.com/jygauchi3535/JyaPRaS-Sim
param([ValidateSet('P1-C','P2-C')][string]$Manuscript='P1-C',[string]$Scenario,[string]$Cable='solar',[string]$Solar='Solar_PV',[string]$Router='Energy_Router',[string]$Grid='Grid_DC',[switch]$Research)
. "$PSScriptRoot/Common.ps1"
Push-Location $ProjectRoot
try {
 $category='Development'
 if($Research){$category='Research'}
 $dir=Join-Path $ProjectRoot ("evidence/$category/SIM-RC1-SUITE/$Manuscript/"+(New-RunId))
 New-Item -ItemType Directory -Force -Path $dir | Out-Null
 Start-Transcript -LiteralPath (Join-Path $dir 'test.log') | Out-Null
 try {
  & gradle --no-daemon classes
  if($LASTEXITCODE -ne 0){throw 'Compilation failed'}
  $classes=Join-Path $ProjectRoot 'build/classes/java/main'
  Write-Fingerprints (Join-Path $dir 'source-fingerprints.csv')
  & java -version
  if($LASTEXITCODE -ne 0){throw 'Java unavailable'}
  if($Manuscript -eq 'P1-C'){
   & java -cp $classes org.jyapras.sim.topology.AdmissionExperiment (Join-Path $dir 'admission')
   if($LASTEXITCODE -ne 0){throw 'Admission fixture export failed'}
   & python (Join-Path $PSScriptRoot 'AdmissionMILP.py') (Join-Path $dir 'admission')
   if($LASTEXITCODE -ne 0){throw 'Admission verification failed'}
   & python (Join-Path $PSScriptRoot 'FinalAdmissionAudit.py') (Join-Path $dir 'admission')
   if($LASTEXITCODE -ne 0){throw 'PFP audit failed'}
   & java -cp $classes org.jyapras.sim.topology.FinalLedgerCheck (Join-Path $dir 'ledger')
   if($LASTEXITCODE -ne 0){throw 'Ledger checks failed'}
   & java -cp $classes org.jyapras.sim.topology.ReleaseCandidateCheck (Join-Path $dir 'rc1')
   if($LASTEXITCODE -ne 0){throw 'RC1 transaction/oracle checks failed'}
   'PARTIAL: E07 in-process only; E01-E04 coverage fixture-based; E08 provenance pending; no distributed protocol validation.'  | Set-Content -LiteralPath (Join-Path $dir 'PARTIAL.txt')
  } else {
   if(!$Scenario){if($Research){throw 'Research requires an explicit saved JYE v3 scenario'};$Scenario=Join-Path $PSScriptRoot 'fixtures/FinalResidential.jye'}
   $Scenario=(Resolve-Path -LiteralPath $Scenario).Path
   & java -cp $classes org.jyapras.sim.electrical.FinalElectricalSuite $ProjectRoot $Scenario $dir $Cable $Solar $Router $Grid
   if($LASTEXITCODE -ne 0){throw 'Electrical suite failed'}
   'PASS: eight categories executed; linked raw traces in evidence/Optimization; independent shared and exclusive granted-trace verification.' | Set-Content -LiteralPath (Join-Path $dir 'SUCCESS.txt')
  }
 } catch {$_ | Out-String | Set-Content -LiteralPath (Join-Path $dir 'FAILURE.txt');throw}
 finally {Stop-Transcript | Out-Null;Write-Host "Suite evidence: $dir"}
} finally {Pop-Location}

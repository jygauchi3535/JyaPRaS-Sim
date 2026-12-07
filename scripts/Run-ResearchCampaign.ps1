param([Parameter(Mandatory=$true)][string]$Configuration,[switch]$Research)
. "$PSScriptRoot/Common.ps1"
$config=(Resolve-Path -LiteralPath $Configuration).Path
Push-Location $ProjectRoot
try {
 & gradle --no-daemon classes
 if($LASTEXITCODE -ne 0){throw 'Compilation failed'}
 $mode=if($Research){'research'}else{'development'}
 & java -cp (Join-Path $ProjectRoot 'build/classes/java/main') org.jyapras.sim.electrical.ResearchCampaign $ProjectRoot $config $mode
 if($LASTEXITCODE -ne 0){throw 'Campaign execution failed'}
} finally {Pop-Location}

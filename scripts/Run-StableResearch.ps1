# JyaPRaS-Sim
# Developed by Prof. Dr. Bishnu Prasad Gautam
# Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
# Project: Jyaguchi Research Ecosystem
# https://github.com/jygauchi3535/JyaPRaS-Sim
param([Parameter(Mandatory=$true)][ValidateSet('P1-C','P2-C','ResidentialBatch','CampusBatch')][string]$Campaign)
. "$PSScriptRoot/StableCommon.ps1"
Push-Location $ProjectRoot
try {
    $commit=Assert-StableTree
    $tag=& git rev-parse 'v0.1.0^{commit}'
    if($LASTEXITCODE -ne 0 -or $tag -ne $commit){throw 'Run only from the frozen v0.1.0 commit'}
    $accepted=@(Get-ChildItem -Path 'evidence/Development/STABLE-v0.1.0' -Directory | Where-Object {(Test-Path (Join-Path $_.FullName 'SUCCESS.txt')) -and ((Get-Content (Join-Path $_.FullName 'git-commit.txt') -Raw).Trim() -eq $commit)})
    if($accepted.Count -eq 0){throw 'Matching local freeze validation evidence required'}
    $record=Join-Path $ProjectRoot ('evidence/Research/STABLE-v0.1.0/'+$Campaign+'/'+(New-RunId))
    New-Item -ItemType Directory -Path $record -Force | Out-Null
    Write-StableEnvironment $record $commit
    $suite=$Campaign -in @('P1-C','P2-C')
    $paper=if($Campaign -eq 'P1-C'){'P1-C'}else{'P2-C'}
    $base=if($suite){Join-Path $ProjectRoot "evidence/Research/SIM-RC1-SUITE/$paper"}else{Join-Path $ProjectRoot 'evidence/Research/SIM-RC1'}
    New-Item -ItemType Directory -Path $base -Force | Out-Null
    $before=@(Get-ChildItem -LiteralPath $base -Directory | ForEach-Object {$_.FullName})
    try {
        if($Campaign -eq 'P1-C'){& "$PSScriptRoot/Run-FinalSuite.ps1" -Manuscript P1-C -Research}
        if($Campaign -eq 'P2-C'){
            $scenario=Join-Path $PSScriptRoot 'fixtures/FinalResidential.jye'
            Copy-Item -LiteralPath $scenario -Destination (Join-Path $record 'baseline.jye')
            & "$PSScriptRoot/Run-FinalSuite.ps1" -Manuscript P2-C -Scenario $scenario -Research
        }
        if(!$suite){
            $config=Join-Path $PSScriptRoot "fixtures/$Campaign.properties"
            Copy-Item -LiteralPath $config -Destination (Join-Path $record 'campaign.properties')
            & "$PSScriptRoot/Run-ResearchCampaign.ps1" -Configuration $config -Research
        }
        if((Assert-StableTree) -ne $commit){throw 'Commit changed during research'}
        $runs=@(Get-ChildItem -LiteralPath $base -Directory | Where-Object {$_.FullName -notin $before})
        if($runs.Count -ne 1){throw 'Expected exactly one new run; do not run campaigns concurrently'}
        $run=$runs[0].FullName
        $run | Set-Content -LiteralPath (Join-Path $record 'run-directory.txt') -Encoding UTF8
        if((Test-Path (Join-Path $run 'FAILURE.txt')) -or !( (Test-Path (Join-Path $run 'SUCCESS.txt')) -or (Test-Path (Join-Path $run 'PARTIAL.txt')) )){throw 'Incomplete research run'}
        $provenance=Join-Path $run 'stable-provenance'
        New-Item -ItemType Directory -Path $provenance | Out-Null
        Get-ChildItem -LiteralPath $record -File | Copy-Item -Destination $provenance
        & "$PSScriptRoot/Export-ManuscriptPackage.ps1" -RunDirectory $run -Manuscript $paper
        'RESEARCH-UNREVIEWED: inspect underlying run status and scientific limitations' | Set-Content -LiteralPath (Join-Path $record 'COMPLETED.txt')
        Write-Host "Research run: $run"
    } catch {$_ | Out-String | Set-Content -LiteralPath (Join-Path $record 'FAILURE.txt');throw}
} finally {Pop-Location}

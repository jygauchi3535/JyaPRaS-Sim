# JyaPRaS-Sim
# Developed by Prof. Dr. Bishnu Prasad Gautam
# Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
# Project: Jyaguchi Research Ecosystem
# https://github.com/jygauchi3535/JyaPRaS-Sim
param([switch]$ConfirmFreeze)
. "$PSScriptRoot/StableCommon.ps1"
if(!$ConfirmFreeze){throw 'Review documentation/STABLE-v0.1.0.md, then use -ConfirmFreeze'}
Push-Location $ProjectRoot
try {
    $commit=Assert-StableTree
    if(@(& git tag --list v0.1.0).Count -ne 0){throw 'v0.1.0 already exists; never retag'}
    $dir=Join-Path $ProjectRoot ('evidence/Development/STABLE-v0.1.0/'+(New-RunId))
    New-Item -ItemType Directory -Path $dir -Force | Out-Null
    Write-StableEnvironment $dir $commit
    try {
        & "$PSScriptRoot/Test-ReleaseCandidate.ps1" | Tee-Object -FilePath (Join-Path $dir 'validation.log')
        if((Assert-StableTree) -ne $commit){throw 'Commit changed during validation'}
        $zip=Join-Path $ProjectRoot ('temp/releases/JyaPRaS-Sim-source-v0.1.0-'+$commit.Substring(0,12)+'.zip')
        if(Test-Path -LiteralPath $zip){throw "Source archive already exists: $zip"}
        & git archive --format=zip "--output=$zip" $commit
        if($LASTEXITCODE -ne 0){throw 'Git source archive failed'}
        & python -m zipfile -t $zip
        if($LASTEXITCODE -ne 0){throw 'Source ZIP validation failed'}
        Get-FileHash -LiteralPath $zip -Algorithm SHA256 | Export-Csv -LiteralPath (Join-Path $dir 'source-archive.csv') -NoTypeInformation
        & git tag -a v0.1.0 $commit -m 'Frozen scientific simulation release v0.1.0'
        if($LASTEXITCODE -ne 0){throw 'Git tag creation failed'}
        'PASS: local regression and source freeze; not manuscript acceptance' | Set-Content -LiteralPath (Join-Path $dir 'SUCCESS.txt')
        Write-Host "[PASS] Frozen v0.1.0 at $commit"
        Write-Host "Source ZIP: $zip"
        Write-Host "Freeze evidence: $dir"
    } catch {$_ | Out-String | Set-Content -LiteralPath (Join-Path $dir 'FAILURE.txt');throw}
} finally {Pop-Location}

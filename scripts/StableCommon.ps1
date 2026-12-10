# JyaPRaS-Sim
# Developed by Prof. Dr. Bishnu Prasad Gautam
# Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
# Project: Jyaguchi Research Ecosystem
# https://github.com/jygauchi3535/JyaPRaS-Sim
. "$PSScriptRoot/Common.ps1"
function Assert-StableTree {
    $head=& git rev-parse HEAD
    if($LASTEXITCODE -ne 0){throw 'Git HEAD unavailable'}
    $tracked=@(& git status --porcelain --untracked-files=no)
    if($LASTEXITCODE -ne 0 -or $tracked.Count -ne 0){throw "Tracked tree must be clean: $tracked"}
    $extra=@(& git ls-files --others --exclude-standard -- . ':(exclude)evidence' ':(exclude)scenarios' ':(exclude)experiments')
    if($LASTEXITCODE -ne 0 -or $extra.Count -ne 0){throw "Unexpected untracked files: $extra"}
    if((Get-Content -LiteralPath 'studio/build.gradle' -Raw) -notmatch "(?m)^\s*version\s*=\s*'0\.1\.0'\s*$"){throw 'Expected Studio v0.1.0'}
    return $head
}
function Write-StableEnvironment([string]$Directory,[string]$Commit){
    $Commit | Set-Content -LiteralPath (Join-Path $Directory 'git-commit.txt') -Encoding ASCII
    'v0.1.0' | Set-Content -LiteralPath (Join-Path $Directory 'release.txt') -Encoding ASCII
    $saved=$ErrorActionPreference
    try {$ErrorActionPreference='Continue';$java=@(& java -version 2>&1 | ForEach-Object {"$_"});if($LASTEXITCODE -ne 0){throw 'Java unavailable'}} finally {$ErrorActionPreference=$saved}
    $java | Set-Content -LiteralPath (Join-Path $Directory 'java.txt') -Encoding UTF8
    $gradle=@(& gradle --version);if($LASTEXITCODE -ne 0){throw 'Gradle unavailable'}
    $gradle | Set-Content -LiteralPath (Join-Path $Directory 'gradle.txt') -Encoding UTF8
    $python=@(& python -c 'import sys,platform,numpy,scipy; print(sys.version); print(platform.platform()); print(numpy.__version__); print(scipy.__version__)')
    if($LASTEXITCODE -ne 0){throw 'Python dependencies unavailable'}
    $python | Set-Content -LiteralPath (Join-Path $Directory 'python.txt') -Encoding UTF8
    Write-Fingerprints (Join-Path $Directory 'source-fingerprints.csv')
}

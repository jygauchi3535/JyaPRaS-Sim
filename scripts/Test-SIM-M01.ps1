# JyaPRaS-Sim
# Developed by Prof. Dr. Bishnu Prasad Gautam
# Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
# Project: Jyaguchi Research Ecosystem
# https://github.com/jygauchi3535/JyaPRaS-Sim
. "$PSScriptRoot/Common.ps1"
$id = New-RunId
$dest = Join-Path $ProjectRoot "evidence/P1-C/SIM-M01/$id"
New-Item -ItemType Directory -Path $dest -Force | Out-Null
Start-Transcript -Path (Join-Path $dest 'test.log') | Out-Null
try {
    Write-Fingerprints (Join-Path $dest 'source-fingerprints.csv')
    Push-Location $ProjectRoot
    try {
        & java -version; if ($LASTEXITCODE -ne 0) { throw 'Java unavailable' }
        & git rev-parse HEAD; if ($LASTEXITCODE -ne 0) { throw 'Git unavailable' }
        & git status --short
        $classes = Join-Path $dest 'classes'
        New-Item -ItemType Directory -Path $classes | Out-Null
        $sources = @(Get-ChildItem -LiteralPath (Join-Path $ProjectRoot 'src/main/java') -Filter '*.java' -File -Recurse | ForEach-Object FullName)
        & javac -encoding UTF-8 -d $classes $sources
        if ($LASTEXITCODE -ne 0) { throw 'Compilation failed' }
        & java -cp $classes org.jyapras.sim.model.ModelCheck
        if ($LASTEXITCODE -ne 0) { throw 'Mathematical checks failed' }
        & java -cp $classes org.jyapras.sim.Main
        if ($LASTEXITCODE -ne 0) { throw 'Bootstrap regression failed' }
        $gradle = (Get-Command gradle -ErrorAction Stop).Source
        & $gradle --no-daemon clean test
        if ($LASTEXITCODE -ne 0) { throw 'Gradle tests failed' }
        Copy-Item -LiteralPath (Join-Path $ProjectRoot 'build/test-results') -Destination $dest -Recurse
        'PASS: mathematical foundation only; no E01-E09 experiments executed' | Set-Content -LiteralPath (Join-Path $dest 'SUCCESS.txt')
    } finally { Pop-Location }
} catch {
    $_ | Out-String | Set-Content -LiteralPath (Join-Path $dest 'FAILURE.txt'); throw
} finally { Stop-Transcript | Out-Null; Write-Output "Evidence: $dest" }

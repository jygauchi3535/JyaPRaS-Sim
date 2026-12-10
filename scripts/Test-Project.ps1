# JyaPRaS-Sim
# Developed by Prof. Dr. Bishnu Prasad Gautam
# Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
# Project: Jyaguchi Research Ecosystem
# https://github.com/jygauchi3535/JyaPRaS-Sim
. "$PSScriptRoot/Common.ps1"
$id = New-RunId
$dest = Join-Path $ProjectRoot "evidence/P1-C/SIM-M00/$id"
New-Item -ItemType Directory -Path $dest -Force | Out-Null
Start-Transcript -Path (Join-Path $dest 'test.log') | Out-Null
try {
    Write-Fingerprints (Join-Path $dest 'source-fingerprints.csv')
    $PSVersionTable | Out-String | Write-Output
    & java -version; if ($LASTEXITCODE -ne 0) { throw 'Java unavailable' }
    & javac -version; if ($LASTEXITCODE -ne 0) { throw 'javac unavailable' }
    $classes = Join-Path $dest 'classes'; New-Item -ItemType Directory -Path $classes | Out-Null
    & javac -encoding UTF-8 -d $classes (Join-Path $ProjectRoot 'src/main/java/org/jyapras/sim/Main.java')
    if ($LASTEXITCODE -ne 0) { throw 'Compilation failed' }
    $out = & java -cp $classes org.jyapras.sim.Main
    if ($LASTEXITCODE -ne 0 -or $out -ne 'JyaPRaS-Sim SIM-M00 bootstrap; simulation not implemented') { throw 'Smoke test failed' }
    Write-Output $out
    $wrapper = Join-Path $ProjectRoot 'gradlew.bat'
    if (Test-Path -LiteralPath $wrapper) { $gradle = $wrapper } else { $gradle = (Get-Command gradle -ErrorAction Stop).Source }
    Push-Location $ProjectRoot
    try {
        & $gradle --version; if ($LASTEXITCODE -ne 0) { throw 'Gradle version check failed' }
        & $gradle --no-daemon clean test; if ($LASTEXITCODE -ne 0) { throw 'Gradle tests failed' }
        Copy-Item -LiteralPath (Join-Path $ProjectRoot 'build/test-results') -Destination $dest -Recurse
    } finally { Pop-Location }
    'PASS: bootstrap only; no simulation experiments executed' | Set-Content -LiteralPath (Join-Path $dest 'SUCCESS.txt')
} catch {
    $_ | Out-String | Set-Content -LiteralPath (Join-Path $dest 'FAILURE.txt'); throw
} finally { Stop-Transcript | Out-Null; Write-Output "Evidence: $dest" }

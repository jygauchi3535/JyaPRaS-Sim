# JyaPRaS-Sim
# Developed by Prof. Dr. Bishnu Prasad Gautam
# Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
# Project: Jyaguchi Research Ecosystem
# https://github.com/jygauchi3535/JyaPRaS-Sim
. "$PSScriptRoot/Common.ps1"
$id=New-RunId
$dest=Join-Path $ProjectRoot "evidence/P2-C/SIM-M04/$id"
New-Item -ItemType Directory -Path $dest -Force | Out-Null
Start-Transcript -Path (Join-Path $dest 'test.log') | Out-Null
try {
    Push-Location $ProjectRoot
    try {
        # Exclude nested Gradle build output from the scientific source fingerprint.
        $rows=@(Get-ProjectFiles | Where-Object { $_.FullName -notmatch '[\\/]studio[\\/](build|\.gradle)[\\/]' } | Sort-Object FullName | ForEach-Object { [pscustomobject]@{path=$_.FullName.Substring($ProjectRoot.Length+1).Replace('\','/');sha256=(Get-FileHash -LiteralPath $_.FullName -Algorithm SHA256).Hash} })
        $rows | Export-Csv -LiteralPath (Join-Path $dest 'source-fingerprints.csv') -NoTypeInformation -Encoding UTF8
        & java -version; if($LASTEXITCODE -ne 0){throw 'Java unavailable'}
        & git rev-parse HEAD; if($LASTEXITCODE -ne 0){throw 'Git unavailable'}
        & git status --short
        & gradle --no-daemon clean test
        if($LASTEXITCODE -ne 0){throw 'Core regression failed'}
        Copy-Item -LiteralPath 'build/test-results' -Destination $dest -Recurse
        $classes=Join-Path $ProjectRoot 'build/classes/java/main'
        & java -cp $classes org.jyapras.sim.model.ModelCheck; if($LASTEXITCODE -ne 0){throw 'SIM-M01 regression failed'}
        & java -cp $classes org.jyapras.sim.topology.TopologyCheck; if($LASTEXITCODE -ne 0){throw 'Topology checks failed'}
        & java -cp $classes org.jyapras.sim.topology.PreviewCheck; if($LASTEXITCODE -ne 0){throw 'Preview checks failed'}
        & java -cp $classes org.jyapras.sim.topology.CatalogCheck; if($LASTEXITCODE -ne 0){throw 'Catalog checks failed'}
        & java -cp $classes org.jyapras.sim.electrical.ElectricalCheck; if($LASTEXITCODE -ne 0){throw 'Electrical checks failed'}
        & java -cp $classes org.jyapras.sim.electrical.GraphBridgeCheck; if($LASTEXITCODE -ne 0){throw 'Graph bridge checks failed'}
        & java -cp $classes org.jyapras.sim.electrical.WorkspaceSyncCheck; if($LASTEXITCODE -ne 0){throw 'Workspace sync checks failed'}
        & java -cp $classes org.jyapras.sim.electrical.ControlCheck; if($LASTEXITCODE -ne 0){throw 'Control checks failed'}
        & java -cp $classes org.jyapras.sim.electrical.SwitchControlCheck; if($LASTEXITCODE -ne 0){throw 'Switch control checks failed'}
        & java -cp $classes org.jyapras.sim.electrical.SharedDeliveryCheck; if($LASTEXITCODE -ne 0){throw 'Shared delivery checks failed'}
        & gradle --no-daemon -p studio clean classes
        if($LASTEXITCODE -ne 0){throw 'JavaFX compilation failed'}
        'PASS: core tests and Studio compilation; manual GUI acceptance still required; no E01-E09 or CE01-CE10 experiments executed' | Set-Content -LiteralPath (Join-Path $dest 'SUCCESS.txt')
    } finally { Pop-Location }
} catch { $_ | Out-String | Set-Content -LiteralPath (Join-Path $dest 'FAILURE.txt'); throw }
finally { Stop-Transcript | Out-Null; Write-Output "Evidence: $dest" }

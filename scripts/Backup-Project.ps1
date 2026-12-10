# JyaPRaS-Sim
# Developed by Prof. Dr. Bishnu Prasad Gautam
# Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
# Project: Jyaguchi Research Ecosystem
# https://github.com/jygauchi3535/JyaPRaS-Sim
. "$PSScriptRoot/Common.ps1"

$id = New-RunId
$dest = Join-Path $ProjectRoot "backups/$id"

New-Item -ItemType Directory -Path $dest | Out-Null

try {
    $excluded = @(
        'backups',
        'temp',
        'staging',
        'build',
        '.gradle'
    )

    $entries = @(
        Get-ChildItem -LiteralPath $ProjectRoot -Force |
        Where-Object { $_.Name -notin $excluded }
    )

    foreach ($entry in $entries) {
        Copy-Item -LiteralPath $entry.FullName `
            -Destination $dest -Recurse -Force
    }

    # Enumerate files before creating the manifest.
    $files = @(
        Get-ChildItem -LiteralPath $dest `
            -File -Recurse -Force |
        Sort-Object FullName
    )

    # Calculate fingerprints in memory.
    $rows = @(
        foreach ($file in $files) {
            $hash = Get-FileHash `
                -LiteralPath $file.FullName `
                -Algorithm SHA256

            [pscustomobject]@{
                path = $file.FullName.Substring(
                    $dest.Length + 1
                ).Replace('\', '/')
                sha256 = $hash.Hash
            }
        }
    )

    # Export only after all fingerprints are calculated.
    $manifest = Join-Path $dest "BACKUP-FINGERPRINTS.csv"

    $rows | Export-Csv -LiteralPath $manifest `
        -NoTypeInformation -Encoding UTF8

    # Independently verify copied files against the source.
    $verified = 0

    foreach ($row in $rows) {
        $backupFile = Join-Path $dest $row.path
        $sourceFile = Join-Path $ProjectRoot $row.path

        $backupHash = (
            Get-FileHash -LiteralPath $backupFile `
                -Algorithm SHA256
        ).Hash

        $sourceHash = (
            Get-FileHash -LiteralPath $sourceFile `
                -Algorithm SHA256
        ).Hash

        if ($backupHash -ne $row.sha256 -or
            $sourceHash -ne $row.sha256) {
            throw "Fingerprint mismatch: $($row.path)"
        }

        $verified++
    }

    Write-Host "[PASS] Backup created" -ForegroundColor Green
    Write-Host "[PASS] Fingerprints generated: $($rows.Count)" `
        -ForegroundColor Green
    Write-Host "[PASS] Files verified: $verified / $($rows.Count)" `
        -ForegroundColor Green

    @(
        "BACKUP VERIFIED"
        "Run ID: $id"
        "Files: $($rows.Count)"
        "Verified: $verified"
        "Timestamp: $(Get-Date -Format o)"
    ) | Set-Content -LiteralPath (
        Join-Path $dest "BACKUP-SUCCESS.txt"
    ) -Encoding UTF8

    Write-Output "Backup: $dest"

} catch {
    $_.ToString() | Set-Content -LiteralPath (
        Join-Path $dest "BACKUP-FAILURE.txt"
    ) -Encoding UTF8

    throw
}
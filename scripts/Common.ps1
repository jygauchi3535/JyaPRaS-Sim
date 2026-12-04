Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$ProjectRoot = Split-Path -Parent $PSScriptRoot
function New-RunId { (Get-Date -Format 'yyyyMMdd-HHmmss-fff') + '-' + ([guid]::NewGuid().ToString('N').Substring(0,8)) }
function Get-ProjectFiles {
    $excluded = @('temp','staging','backups','logs','build','.gradle','.git','results','evidence','releases')
    Get-ChildItem -LiteralPath $ProjectRoot -Force | Where-Object { $_.Name -notin $excluded } | ForEach-Object {
        if ($_.PSIsContainer) { Get-ChildItem -LiteralPath $_.FullName -File -Recurse -Force } else { $_ }
    }
}
function Write-Fingerprints([string]$Destination) {
    $rows = @(Get-ProjectFiles | Sort-Object FullName | ForEach-Object {
        [pscustomobject]@{path=$_.FullName.Substring($ProjectRoot.Length+1).Replace('\','/'); sha256=(Get-FileHash -LiteralPath $_.FullName -Algorithm SHA256).Hash}
    })
    $rows | Export-Csv -LiteralPath $Destination -NoTypeInformation -Encoding UTF8
}

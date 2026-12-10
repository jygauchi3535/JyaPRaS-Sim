# JyaPRaS-Sim
# Developed by Prof. Dr. Bishnu Prasad Gautam
# Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
# Project: Jyaguchi Research Ecosystem
# https://github.com/jygauchi3535/JyaPRaS-Sim
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$ProjectRoot = Split-Path -Parent $PSScriptRoot
function New-RunId { (Get-Date -Format 'yyyyMMdd-HHmmss-fff') + '-' + ([guid]::NewGuid().ToString('N').Substring(0,8)) }
function Get-ProjectFiles {
    $excluded = @('temp','staging','backups','logs','build','.gradle','.git','results','evidence','releases','__pycache__','.venv','venv')
    function Visit-SourceDirectory([string]$Directory) {
        Get-ChildItem -LiteralPath $Directory -Force | ForEach-Object {
            if ($_.Name -notin $excluded -and $_.Name -notlike '*.lock' -and -not ($_.Attributes -band [IO.FileAttributes]::ReparsePoint)) {
                if ($_.PSIsContainer) { Visit-SourceDirectory $_.FullName } else { $_ }
            }
        }
    }
    Visit-SourceDirectory $ProjectRoot
}
function Write-Fingerprints([string]$Destination) {
    $rows = @(Get-ProjectFiles | Sort-Object FullName | ForEach-Object {
        [pscustomobject]@{path=$_.FullName.Substring($ProjectRoot.Length+1).Replace('\','/'); sha256=(Get-FileHash -LiteralPath $_.FullName -Algorithm SHA256).Hash}
    })
    $rows | Export-Csv -LiteralPath $Destination -NoTypeInformation -Encoding UTF8
}

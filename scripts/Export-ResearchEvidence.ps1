. "$PSScriptRoot/Common.ps1"
Push-Location $ProjectRoot
try {
 $dest=Join-Path $ProjectRoot ('temp/JyaPRaS-Research-Evidence-v0.0.6.2-'+(New-RunId)+'.zip')
 New-Item -ItemType Directory -Force -Path (Split-Path -Parent $dest) | Out-Null
 $folders=@('scenarios','experiments','evidence') | Where-Object {Test-Path -LiteralPath $_ -PathType Container}
 if(@($folders).Count -eq 0){throw 'No research directories found'}
 Compress-Archive -LiteralPath $folders -DestinationPath $dest -CompressionLevel Optimal
 Get-FileHash -LiteralPath $dest -Algorithm SHA256
 Write-Host "Evidence ZIP: $dest"
} finally {Pop-Location}

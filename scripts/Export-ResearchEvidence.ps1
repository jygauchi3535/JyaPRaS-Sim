. "$PSScriptRoot/Common.ps1"
Push-Location $ProjectRoot
try {
 & "$PSScriptRoot/Initialize-ArtifactDirectories.ps1"
 $build=Get-Content -LiteralPath (Join-Path $ProjectRoot 'studio/build.gradle') -Raw
 if($build -notmatch "(?m)^\s*version\s*=\s*'([0-9]+(?:\.[0-9]+)+(?:-RC[0-9]+)?)'\s*$"){throw 'Unable to determine Studio version'}
 $version=$Matches[1]
 $dest=Join-Path $ProjectRoot ("temp/research-evidence/JyaPRaS-Research-Evidence-v$version-"+(New-RunId)+'.zip')
 $folders=@('scenarios','experiments','evidence') | Where-Object {Test-Path -LiteralPath $_ -PathType Container}
 if(@($folders).Count -eq 0){throw 'No research directories found'}
 Compress-Archive -LiteralPath $folders -DestinationPath $dest -CompressionLevel Optimal
 Get-FileHash -LiteralPath $dest -Algorithm SHA256
 Write-Host "Evidence ZIP: $dest" -ForegroundColor Green
} finally {Pop-Location}

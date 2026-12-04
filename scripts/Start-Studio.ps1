. "$PSScriptRoot/Common.ps1"
Push-Location $ProjectRoot
try {
    $gradle=(Get-Command gradle -ErrorAction Stop).Source
    & $gradle --no-daemon -p studio runStudio
    if($LASTEXITCODE -ne 0){throw 'Studio failed to launch or exited with error'}
} finally { Pop-Location }

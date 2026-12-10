# JyaPRaS-Sim
# Developed by Prof. Dr. Bishnu Prasad Gautam
# Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
# Project: Jyaguchi Research Ecosystem
# https://github.com/jygauchi3535/JyaPRaS-Sim
. "$PSScriptRoot/Common.ps1"
Push-Location $ProjectRoot
try {
    $gradle=(Get-Command gradle -ErrorAction Stop).Source
    & $gradle --no-daemon -p studio runStudio
    if($LASTEXITCODE -ne 0){throw 'Studio failed to launch or exited with error'}
} finally { Pop-Location }

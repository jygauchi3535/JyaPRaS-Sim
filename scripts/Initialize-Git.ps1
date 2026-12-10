# JyaPRaS-Sim
# Developed by Prof. Dr. Bishnu Prasad Gautam
# Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
# Project: Jyaguchi Research Ecosystem
# https://github.com/jygauchi3535/JyaPRaS-Sim
. "$PSScriptRoot/Common.ps1"
Push-Location $ProjectRoot
try {
    if (Test-Path -LiteralPath '.git') { Write-Output 'Git repository already exists'; return }
    & git init -b main
    if ($LASTEXITCODE -ne 0) { throw 'Git initialization failed' }
    & git status --short
    Write-Output 'Review files before staging or committing. No remote configured.'
} finally { Pop-Location }

. "$PSScriptRoot/Common.ps1"
Push-Location $ProjectRoot
try {
    if (Test-Path -LiteralPath '.git') { Write-Output 'Git repository already exists'; return }
    & git init -b main
    if ($LASTEXITCODE -ne 0) { throw 'Git initialization failed' }
    & git status --short
    Write-Output 'Review files before staging or committing. No remote configured.'
} finally { Pop-Location }

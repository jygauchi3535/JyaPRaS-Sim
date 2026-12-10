# JyaPRaS-Sim
# Developed by Prof. Dr. Bishnu Prasad Gautam
# Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
# Project: Jyaguchi Research Ecosystem
# https://github.com/jygauchi3535/JyaPRaS-Sim
param([Parameter(Mandatory=$true)][string]$ZipFile)
. "$PSScriptRoot/Common.ps1"
& "$PSScriptRoot/Initialize-ArtifactDirectories.ps1"
if([IO.Path]::IsPathRooted($ZipFile)){$zip=$ZipFile}else{
    $zip=Join-Path $ProjectRoot "temp/releases/$ZipFile"
    if(!(Test-Path -LiteralPath $zip -PathType Leaf)){$zip=Join-Path $ProjectRoot "temp/$ZipFile"}
}
if(!(Test-Path -LiteralPath $zip -PathType Leaf)){throw "Release ZIP not found: $zip"}
$stage=Join-Path $ProjectRoot ('temp/staging/release-'+(New-RunId))
Expand-Archive -LiteralPath $zip -DestinationPath $stage
& (Join-Path $stage 'Install-Release.ps1') -ProjectRoot $ProjectRoot

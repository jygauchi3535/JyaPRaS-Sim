# JyaPRaS-Sim
# Developed by Prof. Dr. Bishnu Prasad Gautam
# Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
# Project: Jyaguchi Research Ecosystem
# https://github.com/jygauchi3535/JyaPRaS-Sim
param([Parameter(Mandatory=$true)][string]$RunDirectory,[ValidateSet('P1-C','P2-C')][string]$Manuscript='P2-C')
. "$PSScriptRoot/Common.ps1"
$run=(Resolve-Path -LiteralPath $RunDirectory).Path
if($run -match '[\\/]SIM-RC1-SUITE[\\/]') {
 & python (Join-Path $PSScriptRoot 'SuitePublication.py') $ProjectRoot $run $Manuscript
} else {
 & python (Join-Path $PSScriptRoot 'PublicationPackage.py') $ProjectRoot $run $Manuscript
}
if($LASTEXITCODE -ne 0){throw 'Publication package failed'}

# Gera a versão Windows do Radar CX: uma pasta com RadarCX.exe e o Java embutido,
# compactada em target\RadarCX-windows.zip. Quem baixar não precisa instalar nada.
#
# Uso (PowerShell, na pasta do projeto, com JAVA_HOME apontando para o JDK 21):
#   .\scripts\gerar-exe.ps1
#
# -SemBuild: pula o Maven (usado no GitHub Actions, que já compilou antes)
param([switch]$SemBuild)

$ErrorActionPreference = 'Stop'
Set-Location (Split-Path $PSScriptRoot -Parent)

$versao = '1.0.0'
$jar = "radar-cx-$versao.jar"

if (-not $SemBuild) {
    .\mvnw.cmd -B clean package -DskipTests
    if ($LASTEXITCODE -ne 0) { throw 'Falha no build do Maven.' }
}

# O jpackage copia TUDO da pasta de entrada, então ela recebe só o .jar
Remove-Item target\jpackage-input, target\dist, target\RadarCX-windows.zip -Recurse -Force -ErrorAction SilentlyContinue
New-Item -ItemType Directory target\jpackage-input | Out-Null
Copy-Item "target\$jar" target\jpackage-input\

$jpackage = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin\jpackage.exe' } else { 'jpackage' }

# --win-console: mostra a janela preta com o aviso "não feche". Fechar ela desliga o sistema.
# --java-options: liga o perfil "desktop" (banco em arquivo + abre a janela do app sozinho).
& $jpackage --type app-image `
    --name RadarCX `
    --app-version $versao `
    --vendor 'Abimael de Menezes Pedro' `
    --description 'Radar CX - análise de reclamações de clientes' `
    --input target\jpackage-input `
    --main-jar $jar `
    --dest target\dist `
    --icon scripts\radarcx.ico `
    --win-console `
    --java-options '-Dspring.profiles.active=desktop'
if ($LASTEXITCODE -ne 0) { throw 'Falha no jpackage.' }

Compress-Archive -Path target\dist\RadarCX -DestinationPath target\RadarCX-windows.zip -Force
Write-Host ''
Write-Host 'Pronto! Arquivo gerado: target\RadarCX-windows.zip'
Write-Host 'Para testar: abra target\dist\RadarCX e dê dois cliques em RadarCX.exe'

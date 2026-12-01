<#
.SYNOPSIS
    Gera o pacote da apresentação: um .zip pequeno que roda o WEG Selection em qualquer PC
    com Docker Desktop, baixando o sistema do Docker Hub.

.DESCRIPTION
    Monta a pasta WEGSelection-Apresentacao (ao lado do back) com os arquivos de
    docker/pacote (compose, INICIAR, PARAR, LEIA-ME), o .env e o backup do banco local, e
    compacta em WEGSelection-Apresentacao.zip.

    O pacote NÃO leva as imagens: o INICIAR baixa miguelsebastiana/weg-backend:latest e
    miguelsebastiana/weg-frontend:latest do Docker Hub. Para o pacote usar código novo,
    publique as imagens no Docker Hub (docker push); não precisa gerar o .zip de novo.

    Rode pelo gerar-pacote-apresentacao.cmd (dois cliques).
#>
$ErrorActionPreference = 'Continue'
$pastaDocker = Split-Path -Parent $MyInvocation.MyCommand.Path
$raizBack = Split-Path -Parent $pastaDocker
$raizProjeto = Split-Path -Parent $raizBack
$destino = Join-Path $raizProjeto 'WEGSelection-Apresentacao'
$zip = Join-Path $raizProjeto 'WEGSelection-Apresentacao.zip'
$arquivoEnv = Join-Path $pastaDocker '.env'

function Etapa([string]$texto) { Write-Host "`n==> $texto" -ForegroundColor Cyan }
function Falha([string]$texto) { Write-Host "`nERRO: $texto" -ForegroundColor Red; exit 1 }

# ------------------------------------------------------------------ 1. Configuração
Etapa 'Conferindo docker/.env'
if (-not (Test-Path $arquivoEnv)) {
    Falha 'Falta o docker/.env. Rode o apresentar.cmd uma vez neste PC (ele cria o arquivo) e gere de novo.'
}
$temNeon = (Get-Content $arquivoEnv | Where-Object { $_ -match '^\s*SPRING_DATASOURCE_PASSWORD\s*=\s*\S' })
if ($temNeon) { Write-Host '    Conexão do Neon: ok.' }
else { Write-Host '    Atenção: o docker/.env não tem a conexão do Neon. No outro PC, use o INICIAR-SEM-INTERNET.cmd.' -ForegroundColor Yellow }

# ------------------------------------------------------------------ 2. Pasta do pacote
Etapa "Montando a pasta $destino"
if (Test-Path $destino) { Remove-Item -Recurse -Force $destino -ErrorAction Stop }
New-Item -ItemType Directory -Force -Path (Join-Path $destino 'banco\initdb') | Out-Null

Copy-Item (Join-Path $pastaDocker 'pacote\*') $destino -Recurse -Force -ErrorAction Stop
Copy-Item $arquivoEnv (Join-Path $destino '.env') -ErrorAction Stop
$backupNovo = Join-Path $pastaDocker '.build\backup\weg_selection.backup'
if (Test-Path $backupNovo) {
    Copy-Item $backupNovo (Join-Path $destino 'banco') -ErrorAction Stop
    Write-Host "    Banco local (plano B): backup do Neon de $((Get-Item $backupNovo).LastWriteTime.ToString('dd/MM/yyyy HH:mm'))."
} else {
    Copy-Item (Join-Path $raizBack 'database\backup\weg_selection.backup') (Join-Path $destino 'banco') -ErrorAction Stop
    Write-Host '    Banco local (plano B): backup antigo do repositório (rode atualizar-banco-local.cmd para os dados de hoje).' -ForegroundColor Yellow
}
Copy-Item (Join-Path $pastaDocker 'initdb\*') (Join-Path $destino 'banco\initdb') -ErrorAction Stop

# Fotos de perfil: o banco guarda só o caminho; o arquivo vai junto no pacote.
New-Item -ItemType Directory -Force -Path (Join-Path $destino 'uploads\usuarios') | Out-Null
$fotos = Join-Path $pastaDocker '.build\uploads\usuarios'
if (Test-Path $fotos) {
    Copy-Item (Join-Path $fotos '*') (Join-Path $destino 'uploads\usuarios') -ErrorAction SilentlyContinue
}
Write-Host "    Fotos de perfil: $(@(Get-ChildItem (Join-Path $destino 'uploads\usuarios') -File).Count) arquivo(s)."

# ------------------------------------------------------------------ 3. Zip
Etapa "Compactando em $zip"
if (Test-Path $zip) { Remove-Item -Force $zip -ErrorAction Stop }
& tar.exe -a -c -f $zip -C $raizProjeto 'WEGSelection-Apresentacao'
if ($LASTEXITCODE -ne 0) { Falha 'Não consegui criar o .zip.' }
Remove-Item -Recurse -Force $destino -ErrorAction SilentlyContinue

$tamanho = [Math]::Round((Get-Item $zip).Length / 1KB)
Write-Host "`nPronto! Pacote gerado:" -ForegroundColor Green
Write-Host "    $zip ($tamanho KB)"
Write-Host '    No outro PC: descompactar e dois cliques no INICIAR.cmd (baixa o sistema do Docker Hub).'
Write-Host '    Atenção: o pacote tem o .env com senhas. Não compartilhe.' -ForegroundColor Yellow

<#
.SYNOPSIS
    Gera o pacote da apresentação: um único .zip que roda o WEG Selection em qualquer PC
    com Docker Desktop, sem código-fonte, Git ou IntelliJ.

.DESCRIPTION
    1. Constrói as imagens com a develop do front e o back desta pasta.
    2. Monta a pasta WEGSelection-Apresentacao (ao lado do back) com as imagens
       (imagens.tar), os arquivos do docker/pacote, o .env e o backup do banco.
    3. Compacta tudo em WEGSelection-Apresentacao.zip.

    Rode pelo gerar-pacote-apresentacao.cmd (dois cliques).
#>
param(
    # Branch do front no GitHub (padrão: develop). Ex.: gerar-pacote-apresentacao.cmd -FrontRamo main
    [string]$FrontRamo = 'develop'
)

$ErrorActionPreference = 'Continue'
$pastaDocker = Split-Path -Parent $MyInvocation.MyCommand.Path
$raizBack = Split-Path -Parent $pastaDocker
$raizProjeto = Split-Path -Parent $raizBack
$destino = Join-Path $raizProjeto 'WEGSelection-Apresentacao'
$zip = Join-Path $raizProjeto 'WEGSelection-Apresentacao.zip'
$imagens = @('weg-selection-backend:apresentacao', 'weg-selection-frontend:apresentacao', 'postgres:18')

function Etapa([string]$texto) { Write-Host "`n==> $texto" -ForegroundColor Cyan }
function Falha([string]$texto) { Write-Host "`nERRO: $texto" -ForegroundColor Red; exit 1 }

# ------------------------------------------------------------------ 1. Imagens
Etapa 'Construindo as imagens com o código mais novo'
& powershell -NoProfile -ExecutionPolicy Bypass -File (Join-Path $pastaDocker 'apresentacao.ps1') -Atualizar -SoConstruir -FrontRamo $FrontRamo
if ($LASTEXITCODE -ne 0) { Falha 'Não consegui construir as imagens (veja as mensagens acima).' }

& docker image inspect postgres:18 *> $null
if ($LASTEXITCODE -ne 0) {
    Write-Host '    Baixando a imagem do PostgreSQL (para o modo sem internet)...'
    & docker pull postgres:18
    if ($LASTEXITCODE -ne 0) { Falha 'Não consegui baixar a imagem postgres:18.' }
}

# ------------------------------------------------------------------ 2. Pasta do pacote
Etapa "Montando a pasta $destino"
if (Test-Path $destino) { Remove-Item -Recurse -Force $destino -ErrorAction Stop }
New-Item -ItemType Directory -Force -Path (Join-Path $destino 'banco\initdb') | Out-Null

Copy-Item (Join-Path $pastaDocker 'pacote\*') $destino -Recurse -Force -ErrorAction Stop
Copy-Item (Join-Path $pastaDocker '.env') (Join-Path $destino '.env') -ErrorAction Stop
$backupNovo = Join-Path $pastaDocker '.build\backup\weg_selection.backup'
if (Test-Path $backupNovo) {
    Copy-Item $backupNovo (Join-Path $destino 'banco') -ErrorAction Stop
    Write-Host "    Banco local do pacote: backup do Neon de $((Get-Item $backupNovo).LastWriteTime.ToString('dd/MM/yyyy HH:mm'))."
} else {
    Copy-Item (Join-Path $raizBack 'database\backup\weg_selection.backup') (Join-Path $destino 'banco') -ErrorAction Stop
    Write-Host '    Banco local do pacote: backup antigo do repositório (rode atualizar-banco-local.cmd para os dados de hoje).' -ForegroundColor Yellow
}
Copy-Item (Join-Path $pastaDocker 'initdb\*') (Join-Path $destino 'banco\initdb') -ErrorAction Stop

# versao.txt: id de cada imagem, para o INICIAR recarregar quando o pacote for mais novo.
$versao = foreach ($imagem in $imagens) { "$imagem $(& docker image inspect -f '{{.Id}}' $imagem)" }
Set-Content -Path (Join-Path $destino 'versao.txt') -Value $versao -Encoding ASCII

Etapa 'Salvando as imagens em imagens.tar (alguns minutos)'
& docker save -o (Join-Path $destino 'imagens.tar') @imagens
if ($LASTEXITCODE -ne 0) { Falha 'Não consegui salvar as imagens.' }

# ------------------------------------------------------------------ 3. Zip
Etapa "Compactando em $zip"
if (Test-Path $zip) { Remove-Item -Force $zip -ErrorAction Stop }
& tar.exe -a -c -f $zip -C $raizProjeto 'WEGSelection-Apresentacao'
if ($LASTEXITCODE -ne 0) { Falha 'Não consegui criar o .zip.' }

# A pasta montada já está dentro do .zip; apagar economiza mais de 1 GB de disco.
Remove-Item -Recurse -Force $destino -ErrorAction SilentlyContinue

$tamanho = [Math]::Round((Get-Item $zip).Length / 1MB)
Write-Host "`nPronto! Pacote gerado:" -ForegroundColor Green
Write-Host "    $zip ($tamanho MB)"
Write-Host '    Leve esse arquivo para o outro PC, descompacte e dê dois cliques em INICIAR.cmd.'
Write-Host '    Atenção: o pacote tem o .env com senhas. Não compartilhe.' -ForegroundColor Yellow

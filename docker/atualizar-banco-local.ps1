<#
.SYNOPSIS
    Atualiza o banco local da apresentação com os dados atuais do Neon.

.DESCRIPTION
    1. Tira um backup do schema weg_selection do Neon (pg_dump da imagem postgres:18, sem
       instalar nada; usa o docker/.env).
    2. Salva em docker/.build/backup/weg_selection.backup (pasta fora do Git: o backup tem
       dados pessoais e não pode ser commitado).
    3. Apaga o banco local antigo, para ele ser restaurado com o backup novo na próxima subida.

    Depois, apresentar.cmd -BancoLocal e o gerar-pacote-apresentacao.cmd já usam o backup novo.
    Rode pelo atualizar-banco-local.cmd (dois cliques).
#>
$ErrorActionPreference = 'Continue'
$pastaDocker = Split-Path -Parent $MyInvocation.MyCommand.Path
$pastaBackup = Join-Path $pastaDocker '.build\backup'
$arquivoBackup = Join-Path $pastaBackup 'weg_selection.backup'
$temporario = Join-Path $pastaBackup 'weg_selection.backup.novo'
. (Join-Path $pastaDocker 'neon.ps1')

function Etapa([string]$texto) { Write-Host "`n==> $texto" -ForegroundColor Cyan }
function Falha([string]$texto) { Write-Host "`nERRO: $texto" -ForegroundColor Red; exit 1 }

Etapa 'Conferindo o Docker'
& docker info *> $null
if ($LASTEXITCODE -ne 0) { Falha 'O Docker não está ligado. Abra o Docker Desktop e rode de novo.' }

Etapa 'Baixando o backup do Neon (precisa de internet)'
New-Item -ItemType Directory -Force -Path $pastaBackup | Out-Null
if (Test-Path $temporario) { Remove-Item -Force $temporario }
try {
    $codigo = Invocar-PostgresNeon (Join-Path $pastaDocker '.env') @(
        'pg_dump', '--format=custom', '--schema=weg_selection', '--no-owner', '--no-privileges',
        '--file=/saida/weg_selection.backup.novo') $pastaBackup
} catch {
    Falha $_.Exception.Message
}
if ($codigo -ne 0 -or -not (Test-Path $temporario) -or (Get-Item $temporario).Length -eq 0) {
    Falha 'Não consegui baixar o backup (internet? senha do Neon no docker/.env?). O banco local não foi alterado.'
}
Move-Item -Force $temporario $arquivoBackup
Write-Host "    Backup salvo: $arquivoBackup ($([Math]::Round((Get-Item $arquivoBackup).Length / 1KB)) KB)"

Etapa 'Apagando o banco local antigo'
Push-Location $pastaDocker
try {
    & docker compose -f docker-compose.apresentacao.yml -f docker-compose.apresentacao.local.yml stop db *> $null
    & docker compose -f docker-compose.apresentacao.yml -f docker-compose.apresentacao.local.yml rm -f db *> $null
} finally {
    Pop-Location
}
& docker volume rm weg-selection-apresentacao_weg_apresentacao_db *> $null
Write-Host '    Pronto: na próxima subida com -BancoLocal ele é restaurado com os dados de hoje.'

Write-Host "`nBanco local atualizado com os dados do Neon de $(Get-Date -Format 'dd/MM/yyyy HH:mm')." -ForegroundColor Green
Write-Host '    Para levar para o pacote: gerar-pacote-apresentacao.cmd'
Write-Host '    O backup tem dados pessoais: fica só nesta máquina e no pacote, nunca no Git.' -ForegroundColor Yellow

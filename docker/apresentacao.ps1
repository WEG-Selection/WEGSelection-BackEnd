<#
.SYNOPSIS
    Sobe o WEG Selection (front + back) no Docker para a apresentação, sem IntelliJ.

.DESCRIPTION
    1. Liga o Docker Desktop, se estiver desligado, e espera ficar pronto.
    2. Exporta o front da branch develop (WEGSelection-Frontend, pasta ao lado do back),
       sem mexer na sua cópia de trabalho do front.
    3. Sobe a API e o front com docker compose (constrói as imagens na primeira vez).
    4. Espera os dois responderem e abre o navegador em http://localhost:3000.

    Rode pelo apresentar.cmd (dois cliques) ou: powershell -File docker\apresentacao.ps1

.PARAMETER BancoLocal
    Usa um PostgreSQL local (restaurado do backup) em vez do Neon. Serve sem internet.
    Login: admin.dev@weg.net com a senha DEV_ADMIN_PASSWORD do docker/.env.

.PARAMETER Atualizar
    Baixa a develop do front de novo e reconstrói as imagens (use depois de um merge).

.PARAMETER FrontRamo
    Branch do front no GitHub a usar (padrão: develop). Ex.: -FrontRamo main

.PARAMETER FrontLocal
    Usa a pasta do front como ela está (branch atual), em vez de exportar a develop.

.PARAMETER Parar
    Para e remove os containers (os dados do banco local e as fotos são mantidos).

.PARAMETER SoConstruir
    Só constrói as imagens, sem subir nada (usado pelo gerar-pacote-apresentacao.cmd).
#>
param(
    [switch]$BancoLocal,
    [switch]$Atualizar,
    [string]$FrontRamo = 'develop',
    [switch]$FrontLocal,
    [switch]$Parar,
    [switch]$SoConstruir
)

# Continue: no Windows PowerShell 5.1, a saida de erro de comandos nativos (docker, git)
# vira excecao com Stop. Cada passo confere o codigo de saida por conta propria.
$ErrorActionPreference = 'Continue'
$pastaDocker = Split-Path -Parent $MyInvocation.MyCommand.Path
$raizBack = Split-Path -Parent $pastaDocker
$raizFront = Join-Path (Split-Path -Parent $raizBack) 'WEGSelection-Frontend'
$pastaBuild = Join-Path $pastaDocker '.build'
$frontExportado = Join-Path $pastaBuild 'frontend'
$urlFront = 'http://localhost:3000'
$urlApi = 'http://localhost:8080/v3/api-docs'

function Etapa([string]$texto) { Write-Host "`n==> $texto" -ForegroundColor Cyan }
function Aviso([string]$texto) { Write-Host "    $texto" -ForegroundColor Yellow }
function Falha([string]$texto) { Write-Host "`nERRO: $texto" -ForegroundColor Red; exit 1 }

function Compose {
    param([string[]]$argumentos)
    $arquivos = @('-f', 'docker-compose.apresentacao.yml')
    if ($BancoLocal -or $Parar) { $arquivos += @('-f', 'docker-compose.apresentacao.local.yml') }
    Push-Location $pastaDocker
    try {
        & docker compose @arquivos @argumentos
        if ($LASTEXITCODE -ne 0) { Falha "docker compose $($argumentos -join ' ') terminou com erro." }
    } finally {
        Pop-Location
    }
}

function DockerPronto {
    & docker info *> $null
    return $LASTEXITCODE -eq 0
}

function EsperarUrl([string]$url, [int]$segundos, [string]$container) {
    $limite = (Get-Date).AddSeconds($segundos)
    while ((Get-Date) -lt $limite) {
        try {
            $resposta = Invoke-WebRequest -Uri $url -UseBasicParsing -TimeoutSec 5
            if ($resposta.StatusCode -lt 500) { return $true }
        } catch {
            # Ainda subindo.
        }
        $estado = (& docker inspect -f '{{.State.Status}}' $container 2>$null)
        if ($estado -eq 'exited' -or $estado -eq 'dead') { return $false }
        Start-Sleep -Seconds 3
    }
    return $false
}

# ------------------------------------------------------------------ 1. Docker
Etapa 'Conferindo o Docker'
if (-not (DockerPronto)) {
    $exe = Join-Path $env:ProgramFiles 'Docker\Docker\Docker Desktop.exe'
    if (-not (Test-Path $exe)) { Falha 'Docker Desktop não encontrado. Instale em https://www.docker.com/products/docker-desktop/' }
    Aviso 'Docker desligado: abrindo o Docker Desktop (pode levar 1 ou 2 minutos)...'
    Start-Process $exe
    $limite = (Get-Date).AddMinutes(4)
    while (-not (DockerPronto)) {
        if ((Get-Date) -gt $limite) { Falha 'O Docker não ficou pronto em 4 minutos. Abra o Docker Desktop e rode de novo.' }
        Start-Sleep -Seconds 3
    }
}
Write-Host '    Docker pronto.'

if ($Parar) {
    Etapa 'Parando o WEG Selection'
    Compose @('down')
    Write-Host "`nPronto: containers parados. Os dados ficam guardados para a próxima vez." -ForegroundColor Green
    exit 0
}

# ------------------------------------------------------------------ 2. Configuração
Etapa 'Conferindo docker/.env'
$arquivoEnv = Join-Path $pastaDocker '.env'
if (-not (Test-Path $arquivoEnv)) {
    Falha "Falta o arquivo docker/.env. Copie docker/.env.example para docker/.env e preencha os valores."
}
$variaveis = @{}
foreach ($linha in Get-Content $arquivoEnv) {
    if ($linha -match '^\s*([A-Z0-9_]+)\s*=\s*(.*)$') { $variaveis[$Matches[1]] = $Matches[2].Trim() }
}
$obrigatorias = @('JWT_SECRET')
if ($BancoLocal) { $obrigatorias += 'DEV_ADMIN_PASSWORD' }
else { $obrigatorias += @('SPRING_DATASOURCE_URL', 'SPRING_DATASOURCE_USERNAME', 'SPRING_DATASOURCE_PASSWORD') }
$faltando = $obrigatorias | Where-Object { -not $variaveis[$_] }
if ($faltando) { Falha "Preencha em docker/.env: $($faltando -join ', ')" }
$backupNovo = Join-Path $pastaBuild 'backup\weg_selection.backup'
if (Test-Path $backupNovo) { $env:BACKUP_LOCAL = $backupNovo } else { Remove-Item Env:BACKUP_LOCAL -ErrorAction SilentlyContinue }
if ($BancoLocal) {
    if (Test-Path $backupNovo) { Write-Host "    Banco: PostgreSQL local, backup do Neon de $((Get-Item $backupNovo).LastWriteTime.ToString('dd/MM/yyyy HH:mm'))." }
    else { Write-Host '    Banco: PostgreSQL local, backup antigo do repositório (rode atualizar-banco-local.cmd para os dados de hoje).' }
} else { Write-Host '    Banco: Neon (o mesmo do IntelliJ). Precisa de internet.' }

# ------------------------------------------------------------------ 3. Código
Etapa 'Preparando o código'
$ramoBack = (& git -C $raizBack rev-parse --abbrev-ref HEAD 2>$null)
Write-Host "    Back: pasta atual, branch $ramoBack."
if ($ramoBack -ne 'develop') { Aviso 'O back não está na develop: a apresentação vai usar esta branch.' }

if ($FrontLocal) {
    if (-not (Test-Path (Join-Path $raizFront 'weg-selection-frontend\Dockerfile'))) {
        Falha 'A pasta do front não tem Dockerfile nesta branch. Rode sem -FrontLocal para usar a develop.'
    }
    $env:FRONTEND_DIR = Join-Path $raizFront 'weg-selection-frontend'
    $ramoFront = (& git -C $raizFront rev-parse --abbrev-ref HEAD 2>$null)
    Write-Host "    Front: pasta local, branch $ramoFront."
} else {
    Remove-Item Env:FRONTEND_DIR -ErrorAction SilentlyContinue
    # .ramo guarda de qual branch veio o front exportado: trocar de branch exporta de novo.
    $arquivoRamo = Join-Path $pastaBuild 'frontend.ramo'
    $ramoExportado = if (Test-Path $arquivoRamo) { (Get-Content $arquivoRamo -Raw).Trim() } else { '' }
    $precisaExportar = $Atualizar -or ($ramoExportado -ne $FrontRamo) -or -not (Test-Path (Join-Path $frontExportado 'Dockerfile'))
    if ($precisaExportar) {
        if (-not (Test-Path $raizFront)) { Falha "Não achei o front em $raizFront (as pastas do back e do front precisam ficar lado a lado)." }
        Write-Host "    Baixando a branch $FrontRamo do front..."
        & git -C $raizFront fetch origin $FrontRamo --quiet
        if ($LASTEXITCODE -ne 0) {
            if (Test-Path (Join-Path $frontExportado 'Dockerfile')) { Aviso 'Sem acesso ao GitHub: usando o front exportado da última vez.'; $precisaExportar = $false }
            else { Falha "Não consegui baixar a branch $FrontRamo do front (nome certo? internet? login do GitHub?)." }
        }
    }
    if ($precisaExportar) {
        New-Item -ItemType Directory -Force -Path $pastaBuild | Out-Null
        $zip = Join-Path $pastaBuild 'frontend.zip'
        & git -C $raizFront archive --format=zip -o $zip "origin/$($FrontRamo):weg-selection-frontend"
        if ($LASTEXITCODE -ne 0) { Falha "Não consegui exportar o front da branch $FrontRamo." }
        if (Test-Path $frontExportado) { Remove-Item -Recurse -Force $frontExportado -ErrorAction Stop }
        Expand-Archive -Path $zip -DestinationPath $frontExportado -Force -ErrorAction Stop
        Remove-Item $zip -Force
        Set-Content -Path $arquivoRamo -Value $FrontRamo -Encoding ASCII
        $Atualizar = $true
    }
    $commitFront = (& git -C $raizFront log -1 --format='%h %cs %s' "origin/$FrontRamo" 2>$null)
    Write-Host "    Front: $FrontRamo ($commitFront)."
}

if ($SoConstruir) {
    Etapa 'Construindo as imagens'
    Compose @('build')
    Write-Host "`nImagens prontas." -ForegroundColor Green
    exit 0
}

# ------------------------------------------------------------------ 4. Liberar portas
# Stacks antigas (docker-compose.yml do Docker Hub, docker-compose.backend.yml) usam
# restart: always e voltam sozinhas quando o Docker liga, ocupando as portas 3000 e 8080.
# Elas só são paradas (nada é apagado); voltam se você rodar o compose delas de novo.
Etapa 'Liberando as portas 3000 e 8080'
$nossos = @('weg_apresentacao_api', 'weg_apresentacao_front', 'weg_apresentacao_db')
$ocupando = @()
foreach ($porta in @(3000, 8080)) {
    $ocupando += (& docker ps --filter "publish=$porta" --format '{{.Names}}' 2>$null) | Where-Object { $_ -and ($nossos -notcontains $_) }
}
$ocupando = $ocupando | Sort-Object -Unique
if ($ocupando) {
    Aviso "Parando containers antigos que ocupam as portas: $($ocupando -join ', ')"
    & docker stop $ocupando *> $null
} else {
    Write-Host '    Portas livres.'
}

# ------------------------------------------------------------------ 5. Subir
$temImagens = $true
foreach ($imagem in @('weg-selection-backend:apresentacao', 'weg-selection-frontend:apresentacao')) {
    & docker image inspect $imagem *> $null
    if ($LASTEXITCODE -ne 0) { $temImagens = $false }
}
if ($Atualizar -or -not $temImagens) {
    Etapa 'Construindo as imagens (na primeira vez leva alguns minutos)'
    Compose @('up', '-d', '--build', '--remove-orphans')
} else {
    Etapa 'Subindo os containers'
    Compose @('up', '-d', '--remove-orphans')
}

# ------------------------------------------------------------------ 6. Esperar e abrir
Etapa 'Esperando a API responder'
if (-not (EsperarUrl $urlApi 240 'weg_apresentacao_api')) {
    Write-Host "`nÚltimas linhas do log da API:" -ForegroundColor Yellow
    & docker logs --tail 40 weg_apresentacao_api
    Falha 'A API não subiu. Veja o log acima (banco fora do ar? variável errada no docker/.env?).'
}
Write-Host '    API pronta.'

Etapa 'Esperando o front responder'
if (-not (EsperarUrl "$urlFront/login" 120 'weg_apresentacao_front')) {
    Write-Host "`nÚltimas linhas do log do front:" -ForegroundColor Yellow
    & docker logs --tail 40 weg_apresentacao_front
    Falha 'O front não subiu. Veja o log acima.'
}

Write-Host "`nPronto! WEG Selection no ar:" -ForegroundColor Green
Write-Host "    Sistema: $urlFront"
Write-Host '    Swagger: http://localhost:8080/swagger-ui.html'
Write-Host '    Para parar: parar-apresentacao.cmd'
Start-Process $urlFront

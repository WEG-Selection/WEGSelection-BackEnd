<#
    WEG Selection: inicia o sistema a partir do pacote da apresentação.
    Use INICIAR.cmd (com internet, banco Neon) ou INICIAR-SEM-INTERNET.cmd (banco local).
    PARAR.cmd desliga tudo.
#>
param(
    [switch]$SemInternet,
    [switch]$Parar
)

# Continue: no Windows PowerShell 5.1, a saída de erro de comandos nativos vira exceção
# com Stop. Cada passo confere o código de saída por conta própria.
$ErrorActionPreference = 'Continue'
$pasta = Split-Path -Parent $MyInvocation.MyCommand.Path
$urlFront = 'http://localhost:3000'
$urlApi = 'http://localhost:8080/v3/api-docs'
$imagens = @('weg-selection-backend:apresentacao', 'weg-selection-frontend:apresentacao', 'postgres:18')

function Etapa([string]$texto) { Write-Host "`n==> $texto" -ForegroundColor Cyan }
function Aviso([string]$texto) { Write-Host "    $texto" -ForegroundColor Yellow }
function Falha([string]$texto) { Write-Host "`nERRO: $texto" -ForegroundColor Red; exit 1 }

function Compose {
    param([string[]]$argumentos)
    $arquivos = @('-f', 'docker-compose.yml')
    if ($SemInternet -or $Parar) { $arquivos += @('-f', 'docker-compose.local.yml') }
    Push-Location $pasta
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

Write-Host '========================================' -ForegroundColor Green
Write-Host '          WEG Selection' -ForegroundColor Green
Write-Host '========================================' -ForegroundColor Green

# ------------------------------------------------------------------ 1. Docker
Etapa 'Conferindo o Docker'
& docker --version *> $null
if ($LASTEXITCODE -ne 0) {
    Falha 'O Docker Desktop não está instalado neste computador. Instale em https://www.docker.com/products/docker-desktop/ e rode de novo.'
}
if (-not (DockerPronto)) {
    $exe = Join-Path $env:ProgramFiles 'Docker\Docker\Docker Desktop.exe'
    if (-not (Test-Path $exe)) { Falha 'Não achei o Docker Desktop. Abra-o pelo menu Iniciar e rode de novo.' }
    Aviso 'Abrindo o Docker Desktop (pode levar 1 ou 2 minutos)...'
    Start-Process $exe
    $limite = (Get-Date).AddMinutes(4)
    while (-not (DockerPronto)) {
        if ((Get-Date) -gt $limite) { Falha 'O Docker não ficou pronto em 4 minutos. Abra o Docker Desktop, espere ficar verde e rode de novo.' }
        Start-Sleep -Seconds 3
    }
}
Write-Host '    Docker pronto.'

if ($Parar) {
    Etapa 'Desligando o WEG Selection'
    Compose @('down')
    Write-Host "`nPronto: sistema desligado." -ForegroundColor Green
    exit 0
}

# ------------------------------------------------------------------ 2. Configuração
if (-not (Test-Path (Join-Path $pasta '.env'))) {
    Falha 'Falta o arquivo .env nesta pasta. Ele vem junto no pacote; descompacte o .zip inteiro.'
}

# ------------------------------------------------------------------ 3. Imagens
Etapa 'Conferindo as imagens do sistema'
$faltando = @()
foreach ($imagem in $imagens) {
    & docker image inspect $imagem *> $null
    if ($LASTEXITCODE -ne 0) { $faltando += $imagem }
}
# versao.txt guarda o id de cada imagem do pacote: pacote novo (código atualizado) recarrega.
$arquivoVersao = Join-Path $pasta 'versao.txt'
if (-not $faltando -and (Test-Path $arquivoVersao)) {
    foreach ($linha in Get-Content $arquivoVersao) {
        $partes = $linha -split '\s+', 2
        if ($partes.Count -lt 2) { continue }
        $idLocal = (& docker image inspect -f '{{.Id}}' $partes[0] 2>$null)
        if ($idLocal -ne $partes[1]) { $faltando += $partes[0] }
    }
    if ($faltando) { Aviso 'Este pacote é mais novo do que as imagens deste computador.' }
}
if ($faltando) {
    $tar = Join-Path $pasta 'imagens.tar'
    if (-not (Test-Path $tar)) { Falha 'Falta o arquivo imagens.tar nesta pasta. Descompacte o .zip inteiro.' }
    Aviso 'Primeira vez neste computador: carregando as imagens (1 a 3 minutos)...'
    & docker load -i $tar
    if ($LASTEXITCODE -ne 0) { Falha 'Não consegui carregar o imagens.tar.' }
} else {
    Write-Host '    Imagens já carregadas.'
}

# ------------------------------------------------------------------ 4. Liberar portas
Etapa 'Liberando as portas 3000 e 8080'
$nossos = @('weg_apresentacao_api', 'weg_apresentacao_front', 'weg_apresentacao_db')
$ocupando = @()
foreach ($porta in @(3000, 8080)) {
    $ocupando += (& docker ps --filter "publish=$porta" --format '{{.Names}}' 2>$null) | Where-Object { $_ -and ($nossos -notcontains $_) }
}
$ocupando = $ocupando | Sort-Object -Unique
if ($ocupando) {
    Aviso "Parando containers que ocupam as portas: $($ocupando -join ', ')"
    & docker stop $ocupando *> $null
} else {
    Write-Host '    Portas livres.'
}

# ------------------------------------------------------------------ 5. Subir
if ($SemInternet) { Etapa 'Subindo o sistema (banco local, sem internet)' }
else { Etapa 'Subindo o sistema (banco Neon, precisa de internet)' }
Compose @('up', '-d', '--remove-orphans')

Etapa 'Esperando a API responder'
if (-not (EsperarUrl $urlApi 240 'weg_apresentacao_api')) {
    Write-Host "`nÚltimas linhas do log da API:" -ForegroundColor Yellow
    & docker logs --tail 30 weg_apresentacao_api
    if ($SemInternet) { Falha 'A API não subiu. Veja o log acima.' }
    Falha 'A API não subiu. Sem internet ou senha do Neon errada no .env? Tente INICIAR-SEM-INTERNET.cmd.'
}
Write-Host '    API pronta.'

Etapa 'Esperando o site responder'
if (-not (EsperarUrl "$urlFront/login" 120 'weg_apresentacao_front')) {
    Write-Host "`nÚltimas linhas do log do site:" -ForegroundColor Yellow
    & docker logs --tail 30 weg_apresentacao_front
    Falha 'O site não subiu. Veja o log acima.'
}

Write-Host "`n========================================" -ForegroundColor Green
Write-Host '  Pronto! WEG Selection no ar.' -ForegroundColor Green
Write-Host "  Sistema: $urlFront" -ForegroundColor Green
Write-Host '  Swagger: http://localhost:8080/swagger-ui.html' -ForegroundColor Green
Write-Host '  Para desligar: PARAR.cmd' -ForegroundColor Green
Write-Host '========================================' -ForegroundColor Green
Start-Process $urlFront

<#
    WEG Selection: sobe o AMBIENTE DE DESENVOLVIMENTO (docker/docker-compose.dev.yml).

    1. Liga o Docker Desktop, se estiver fechado.
    2. Libera as portas do sistema (3000, 8080 e 8025): para os containers que estiverem
       usando essas portas e encerra os programas que estiverem escutando nelas.
    3. Sobe banco, API, front e Mailpit e abre o navegador quando o sistema responder.

    Uso: dois cliques em iniciar.cmd (raiz do repositório)
         ou: powershell -ExecutionPolicy Bypass -File docker\iniciar-dev.ps1
#>
$ErrorActionPreference = 'Continue'

# Em alguns PCs o PATH não tem as pastas do Windows, do PowerShell ou do Docker, e aí
# "docker" não é reconhecido. Completa o PATH só para este processo (não muda nada no PC).
$pastasNecessarias = @(
    (Join-Path $env:SystemRoot 'System32'),
    $env:SystemRoot,
    (Join-Path $env:SystemRoot 'System32\Wbem'),
    (Join-Path $env:SystemRoot 'System32\WindowsPowerShell\v1.0'),
    (Join-Path $env:ProgramFiles 'Docker\Docker\resources\bin')
)
$pastasAtuais = @("$env:PATH" -split ';' | Where-Object { $_ } | ForEach-Object { $_.TrimEnd('\') })
foreach ($pasta in $pastasNecessarias) {
    if ((Test-Path $pasta) -and ($pastasAtuais -notcontains $pasta.TrimEnd('\'))) { $env:PATH = "$pasta;$env:PATH" }
}

$raiz = Split-Path -Parent $PSScriptRoot
$compose = Join-Path $PSScriptRoot 'docker-compose.dev.yml'
$projeto = 'weg-selection-dev'
$portas = @(
    @{ Numero = 3000; Nome = 'front-end' },
    @{ Numero = 8080; Nome = 'API' },
    @{ Numero = 8025; Nome = 'Mailpit' }
)

function Etapa([string]$texto) { Write-Host ''; Write-Host "==> $texto" -ForegroundColor Cyan }
function Aviso([string]$texto) { Write-Host "    $texto" -ForegroundColor Yellow }
function Falha([string]$texto) { Write-Host ''; Write-Host "ERRO: $texto" -ForegroundColor Red; exit 1 }

function DockerPronto {
    & docker info *> $null
    return $LASTEXITCODE -eq 0
}

# ------------------------------------------------------------------ 1. Docker
Etapa 'Conferindo o Docker'
if (-not (Get-Command docker -ErrorAction SilentlyContinue)) {
    Falha 'Docker não encontrado. Instale o Docker Desktop: https://www.docker.com/products/docker-desktop/'
}
if (-not (DockerPronto)) {
    $exe = Join-Path $env:ProgramFiles 'Docker\Docker\Docker Desktop.exe'
    if (-not (Test-Path $exe)) { Falha 'Docker Desktop não encontrado. Instale em https://www.docker.com/products/docker-desktop/' }
    Write-Host '    Abrindo o Docker Desktop...'
    Start-Process $exe
    $limite = (Get-Date).AddMinutes(3)
    while (-not (DockerPronto)) {
        if ((Get-Date) -gt $limite) { Falha 'O Docker Desktop não ficou pronto em 3 minutos. Abra-o manualmente e rode de novo.' }
        Start-Sleep -Seconds 3
    }
}
Write-Host '    Docker pronto.'

# ------------------------------------------------------------------ 2. Portas
function Ocupantes([int]$numero) {
    return @(Get-NetTCPConnection -LocalPort $numero -State Listen -ErrorAction SilentlyContinue |
        Select-Object -ExpandProperty OwningProcess -Unique)
}

function Liberar-Portas {
    # Este ambiente também desce: assim o compose não briga com os próprios containers
    # antigos pela porta (os dados do banco ficam no volume e não se perdem).
    & docker compose -f $compose down --remove-orphans *> $null

    foreach ($porta in $portas) {
        $numero = $porta.Numero

        # Qualquer container que ainda publique a porta.
        $containers = & docker ps --filter "publish=$numero" --format '{{.ID}} {{.Names}}' 2>$null
        foreach ($linha in @($containers)) {
            if ($linha -notmatch '^([0-9a-f]{12}) (\S+)$') { continue }
            Aviso "Porta $numero ocupada pelo container '$($Matches[2])': parando."
            & docker stop $Matches[1] *> $null
        }

        # Programas fora do Docker escutando na porta (npm run dev, IntelliJ, outro servidor...).
        foreach ($processoId in (Ocupantes $numero)) {
            if (-not $processoId) { continue }
            $processo = Get-Process -Id $processoId -ErrorAction SilentlyContinue
            if (-not $processo) { continue }
            # Processos do Docker só repassam portas de containers, que já foram parados acima.
            if ($processo.ProcessName -match '^(com\.docker\.|docker|wslrelay|vpnkit)') { continue }
            if ($processoId -le 4) {
                Aviso "Porta $numero usada por um serviço do Windows (PID $processoId); não dá para encerrar daqui."
                continue
            }
            Aviso "Porta $numero ocupada por '$($processo.ProcessName)' (PID $processoId): encerrando."
            Stop-Process -Id $processoId -Force -ErrorAction SilentlyContinue
        }

        # Espera o Windows soltar a porta de verdade (até 30 s).
        $limite = (Get-Date).AddSeconds(30)
        while ((Ocupantes $numero).Count -gt 0 -and (Get-Date) -lt $limite) { Start-Sleep -Milliseconds 500 }
        foreach ($processoId in (Ocupantes $numero)) {
            $nome = (Get-Process -Id $processoId -ErrorAction SilentlyContinue).ProcessName
            Aviso "Porta $numero ainda presa por '$nome' (PID $processoId)."
        }
    }
}

# ------------------------------------------------------------------ 3. Subir
Etapa 'Baixando as imagens'
& docker compose -f $compose pull --quiet frontend mailpit

$subiu = $false
for ($tentativa = 1; $tentativa -le 3 -and -not $subiu; $tentativa++) {
    Etapa "Liberando as portas 3000, 8080 e 8025 (tentativa $tentativa de 3)"
    Liberar-Portas
    Etapa 'Subindo banco, API, front-end e Mailpit (na primeira vez leva alguns minutos)'
    & docker compose -f $compose up -d --build
    if ($LASTEXITCODE -eq 0) { $subiu = $true } else { Aviso 'Não subiu; liberando as portas de novo...'; Start-Sleep -Seconds 5 }
}
if (-not $subiu) {
    Falha 'O docker compose falhou 3 vezes. Feche programas que usem as portas 3000, 8080 ou 8025 (ou reinicie o Docker Desktop) e rode de novo.'
}

Etapa 'Esperando o sistema responder'
$limite = (Get-Date).AddMinutes(5)
$pronto = $false
while ((Get-Date) -lt $limite) {
    try {
        $api = Invoke-WebRequest -Uri 'http://localhost:8080/swagger-ui.html' -UseBasicParsing -TimeoutSec 5
        $site = Invoke-WebRequest -Uri 'http://localhost:3000/login' -UseBasicParsing -TimeoutSec 5
        if ($api.StatusCode -lt 500 -and $site.StatusCode -lt 500) { $pronto = $true; break }
    } catch {
        # Ainda subindo.
    }
    $estado = (& docker inspect -f '{{.State.Status}}' weg_dev_api 2>$null)
    if ($estado -eq 'exited' -or $estado -eq 'dead') { break }
    Start-Sleep -Seconds 3
}
if (-not $pronto) {
    Falha "O sistema não respondeu. Veja os logs com: docker compose -f docker/docker-compose.dev.yml logs backend"
}

Write-Host ''
Write-Host 'WEG Selection rodando!' -ForegroundColor Green
Write-Host '    Sistema:  http://localhost:3000'
Write-Host '    API:      http://localhost:8080/swagger-ui.html'
Write-Host '    E-mails:  http://localhost:8025'
Write-Host '    Login:    admin.dev@weg.net (ou coordenador1@weg.dev, autor@weg.dev, gestao@weg.dev), senha Dev@2026'
Write-Host '    Parar:    docker compose -f docker/docker-compose.dev.yml down'
Start-Process 'http://localhost:3000'
exit 0

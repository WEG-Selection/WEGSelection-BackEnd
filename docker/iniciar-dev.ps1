<#
    WEG Selection: sobe o AMBIENTE DE DESENVOLVIMENTO (docker/docker-compose.dev.yml).

    1. Liga o Docker Desktop, se estiver fechado.
    2. Libera as portas do sistema (3000, 8080 e 8025): para os containers que estiverem
       usando essas portas e tenta encerrar os programas que estiverem escutando nelas.
       Se uma porta continuar presa (programa de outro usuário, serviço do Windows, falta
       de permissão de administrador ou porta reservada pelo Windows/Hyper-V), usa a
       próxima porta livre (ex.: 3001) em vez de desistir.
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
# Porta preferida de cada serviço (dá para trocar antes com $env:PORTA_FRONT etc.). "Usada"
# é a porta que vai valer de fato: a preferida ou, se ela estiver presa, a próxima livre.
function PortaPreferida([string]$variavel, [int]$padrao) {
    $valor = [Environment]::GetEnvironmentVariable($variavel)
    if ($valor -match '^\d+$') { return [int]$valor }
    return $padrao
}
$portas = @(
    @{ Numero = (PortaPreferida 'PORTA_FRONT' 3000); Nome = 'front-end'; Variavel = 'PORTA_FRONT' },
    @{ Numero = (PortaPreferida 'PORTA_API' 8080);   Nome = 'API';       Variavel = 'PORTA_API' },
    @{ Numero = (PortaPreferida 'PORTA_EMAIL' 8025); Nome = 'Mailpit';   Variavel = 'PORTA_EMAIL' }
)
foreach ($porta in $portas) { $porta.Usada = $porta.Numero }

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
        $encerrou = $false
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
            try {
                Stop-Process -Id $processoId -Force -ErrorAction Stop
                $encerrou = $true
            } catch {
                # Sem permissão de administrador ou processo de outro usuário: não insiste.
                Aviso "Sem permissão para encerrar '$($processo.ProcessName)'; o sistema vai usar outra porta."
            }
        }

        # Espera o Windows soltar a porta de verdade (até 15 s), só se algo foi encerrado.
        if ($encerrou) {
            $limite = (Get-Date).AddSeconds(15)
            while ((Ocupantes $numero).Count -gt 0 -and (Get-Date) -lt $limite) { Start-Sleep -Milliseconds 500 }
        }
    }
}

# Testa se a porta pode ser usada de verdade, abrindo e fechando um "ouvinte" nela. Pega
# também o que o Get-NetTCPConnection não mostra: portas reservadas pelo Windows (Hyper-V,
# WSL) e portas que um serviço reservou sem estar escutando.
function PortaLivre([int]$numero) {
    $ouvinte = $null
    try {
        $ouvinte = New-Object System.Net.Sockets.TcpListener ([System.Net.IPAddress]::Any), $numero
        $ouvinte.Start()
        return $true
    } catch {
        return $false
    } finally {
        if ($ouvinte) { $ouvinte.Stop() }
    }
}

# Para cada serviço, fica com a porta preferida se ela estiver livre; senão usa a próxima
# livre (até +200). O docker-compose.dev.yml lê as portas de PORTA_FRONT, PORTA_API e
# PORTA_EMAIL.
function Escolher-Portas {
    $escolhidas = @()
    foreach ($porta in $portas) {
        $usada = $null
        for ($candidata = $porta.Numero; $candidata -le $porta.Numero + 200; $candidata++) {
            if ($escolhidas -contains $candidata) { continue }
            if (PortaLivre $candidata) { $usada = $candidata; break }
        }
        if (-not $usada) {
            Falha "Nenhuma porta livre entre $($porta.Numero) e $($porta.Numero + 200) para o $($porta.Nome)."
        }
        if ($usada -ne $porta.Numero) {
            Aviso "Porta $($porta.Numero) do $($porta.Nome) continua presa: usando a porta $usada."
        }
        $porta.Usada = $usada
        $escolhidas += $usada
        Set-Item "env:$($porta.Variavel)" "$usada"
    }
}

# ------------------------------------------------------------------ 3. Subir
Etapa 'Baixando as imagens'
& docker compose -f $compose pull --quiet frontend mailpit

$subiu = $false
for ($tentativa = 1; $tentativa -le 3 -and -not $subiu; $tentativa++) {
    $lista = ($portas | ForEach-Object { $_.Numero }) -join ', '
    Etapa "Liberando as portas $lista (tentativa $tentativa de 3)"
    Liberar-Portas
    Escolher-Portas
    Etapa 'Subindo banco, API, front-end e Mailpit (na primeira vez leva alguns minutos)'
    & docker compose -f $compose up -d --build
    if ($LASTEXITCODE -eq 0) { $subiu = $true } else { Aviso 'Não subiu; tentando de novo...'; Start-Sleep -Seconds 5 }
}
if (-not $subiu) {
    Falha 'O docker compose falhou 3 vezes. Reinicie o Docker Desktop e rode de novo; se continuar, veja a mensagem de erro acima.'
}

$portaFront = ($portas | Where-Object { $_.Variavel -eq 'PORTA_FRONT' }).Usada
$portaApi = ($portas | Where-Object { $_.Variavel -eq 'PORTA_API' }).Usada
$portaEmail = ($portas | Where-Object { $_.Variavel -eq 'PORTA_EMAIL' }).Usada

Etapa 'Esperando o sistema responder'
$limite = (Get-Date).AddMinutes(5)
$pronto = $false
while ((Get-Date) -lt $limite) {
    try {
        $api = Invoke-WebRequest -Uri "http://localhost:$portaApi/actuator/health" -UseBasicParsing -TimeoutSec 5
        $site = Invoke-WebRequest -Uri "http://localhost:$portaFront/login" -UseBasicParsing -TimeoutSec 5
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

# Só depois da API no ar: ela completa o schema do backup (colunas novas) ao subir.
# O script roda uma vez por banco; nas próximas vezes só confere a marca e sai.
Etapa 'Conferindo os dados de demonstração (turmas, notas, vagas e processo seletivo)'
$dadosDemo = Join-Path $PSScriptRoot 'dev\dados-demonstracao.sql'
& docker cp $dadosDemo weg_dev_db:/tmp/dados-demonstracao.sql *> $null
& docker exec weg_dev_db psql -U weg -d weg_selection -v ON_ERROR_STOP=1 -q -f /tmp/dados-demonstracao.sql
if ($LASTEXITCODE -ne 0) {
    Aviso 'Não deu para aplicar os dados de demonstração (o sistema funciona mesmo assim; veja a mensagem acima).'
}

Write-Host ''
Write-Host 'WEG Selection rodando!' -ForegroundColor Green
Write-Host "    Sistema:  http://localhost:$portaFront"
Write-Host "    API:      http://localhost:$portaApi/swagger-ui.html"
Write-Host "    E-mails:  http://localhost:$portaEmail"
Write-Host '    Login:    admin.dev@weg.net (ou coordenador1@weg.dev, autor@weg.dev, gestao@weg.dev), senha Dev@2026'
Write-Host '    Parar:    docker compose -f docker/docker-compose.dev.yml down'
Start-Process "http://localhost:$portaFront"
exit 0

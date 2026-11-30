<#
    Funções de apoio para falar com o Neon pelo Docker (psql e pg_dump da imagem postgres:18),
    sem instalar nada e sem mostrar a senha. Os dados de acesso vêm do docker/.env
    (SPRING_DATASOURCE_URL no formato JDBC, USERNAME e PASSWORD).

    Uso: . "$PSScriptRoot\neon.ps1"   (carrega as funções)
#>

function Ler-EnvDocker([string]$arquivo) {
    $valores = @{}
    foreach ($linha in Get-Content $arquivo) {
        if ($linha -match '^\s*([A-Z0-9_]+)\s*=\s*(.*)$') { $valores[$Matches[1]] = $Matches[2].Trim() }
    }
    return $valores
}

# Converte jdbc:postgresql://host[:porta]/banco?params em variáveis PG* para o libpq.
function Obter-VariaveisNeon([string]$arquivoEnv) {
    $env_ = Ler-EnvDocker $arquivoEnv
    $url = $env_['SPRING_DATASOURCE_URL']
    if (-not $url -or $url -notmatch '^jdbc:postgresql://([^/:?]+)(?::(\d+))?/([^?]+)(?:\?(.*))?$') {
        throw 'SPRING_DATASOURCE_URL no docker/.env não está no formato jdbc:postgresql://host/banco?...'
    }
    $vars = @{
        PGHOST     = $Matches[1]
        PGPORT     = $(if ($Matches[2]) { $Matches[2] } else { '5432' })
        PGDATABASE = $Matches[3]
        PGUSER     = $env_['SPRING_DATASOURCE_USERNAME']
        PGPASSWORD = $env_['SPRING_DATASOURCE_PASSWORD']
        PGSSLMODE  = 'require'
    }
    if ($Matches[4] -match '(?:^|&)sslmode=([^&]+)') { $vars.PGSSLMODE = $Matches[1] }
    return $vars
}

# Roda um comando da imagem postgres:18 com as variáveis do Neon (a senha vai por variável
# de ambiente do processo, nunca na linha de comando visível).
function Invocar-PostgresNeon([string]$arquivoEnv, [string[]]$comando, [string]$montarPasta) {
    $vars = Obter-VariaveisNeon $arquivoEnv
    $argumentos = @('run', '--rm')
    foreach ($nome in $vars.Keys) {
        Set-Item -Path "Env:$nome" -Value $vars[$nome]
        $argumentos += @('-e', $nome)
    }
    if ($montarPasta) { $argumentos += @('-v', "$($montarPasta):/saida") }
    $argumentos += 'postgres:18'
    $argumentos += $comando
    try {
        & docker @argumentos
        return $LASTEXITCODE
    } finally {
        foreach ($nome in $vars.Keys) { Remove-Item -Path "Env:$nome" -ErrorAction SilentlyContinue }
    }
}

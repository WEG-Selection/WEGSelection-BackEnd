@echo off
setlocal
cd /d "%~dp0"

if not defined JAVA_HOME for /d %%d in ("%USERPROFILE%\.jdks\*21*") do set "JAVA_HOME=%%d"

for /f "delims=" %%i in ('git status --porcelain --untracked-files^=no') do (
    echo Existem alteracoes pendentes no projeto. Nada foi executado.
    git status --short --untracked-files=no
    goto fim
)

echo [1/4] Atualizando a develop...
git switch develop || goto erro
git pull origin develop || goto erro

echo [2/4] Preparando a branch test/qa-daniel...
git switch test/qa-daniel 2>nul || git switch -c test/qa-daniel || goto erro
if not exist evidencias-daniel mkdir evidencias-daniel

echo [3/4] Rodando a suite principal. Aguarde alguns minutos...
call mvnw.cmd -B -ntp clean verify > evidencias-daniel\mvn-verify.log 2>&1
set "RESULTADO_VERIFY=%errorlevel%"
if exist target\site\jacoco\jacoco.csv copy /y target\site\jacoco\jacoco.csv evidencias-daniel\jacoco-inicial.csv >nul

echo [4/4] Reproduzindo as nao conformidades. Falhas aqui sao esperadas...
call mvnw.cmd -B -ntp test -Pnao-conformidades > evidencias-daniel\mvn-nao-conformidades.log 2>&1

echo.
echo Concluido. Codigo da suite principal: %RESULTADO_VERIFY% (0 = sucesso)
echo Logs salvos em evidencias-daniel. Volte ao Claude e escreva: rodei
goto fim

:erro
echo.
echo Um comando do Git falhou. Copie a mensagem acima e envie ao Claude.

:fim
echo.
pause

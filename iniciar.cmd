@echo off
setlocal
rem Sobe o WEG Selection local (ambiente de desenvolvimento), liberando as portas 3000, 8080 e 8025.
rem Coloca as pastas do Windows, do PowerShell e do Docker no PATH desta janela: em alguns PCs
rem elas nao estao, e ai "powershell" ou "docker" nao sao reconhecidos. Nao muda nada no PC.
set "PATH=%SystemRoot%\System32;%SystemRoot%;%SystemRoot%\System32\Wbem;%SystemRoot%\System32\WindowsPowerShell\v1.0;%ProgramFiles%\Docker\Docker\resources\bin;%PATH%"

set "PS_EXE=%SystemRoot%\System32\WindowsPowerShell\v1.0\powershell.exe"
if not exist "%PS_EXE%" set "PS_EXE="
if not defined PS_EXE for %%P in (pwsh.exe) do if not "%%~$PATH:P"=="" set "PS_EXE=%%~$PATH:P"
if not defined PS_EXE goto sem_powershell

"%PS_EXE%" -NoProfile -ExecutionPolicy Bypass -File "%~dp0docker\iniciar-dev.ps1"
if errorlevel 1 pause
exit /b

:sem_powershell
rem Sem PowerShell nenhum: sobe direto pelo Docker, sem a etapa de liberar as portas.
echo PowerShell nao encontrado: subindo direto pelo Docker.
docker compose -f "%~dp0docker\docker-compose.dev.yml" up -d --build
if errorlevel 1 goto falhou
echo.
echo WEG Selection subindo. Em 1 ou 2 minutos acesse http://localhost:3000
echo Login: admin.dev@weg.net  senha Dev@2026
start "" http://localhost:3000
pause
exit /b 0

:falhou
echo.
echo ERRO: o Docker nao subiu o sistema. Confira se o Docker Desktop esta instalado e aberto.
pause
exit /b 1

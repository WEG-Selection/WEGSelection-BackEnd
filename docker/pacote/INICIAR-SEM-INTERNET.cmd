@echo off
title WEG Selection - iniciar sem internet
rem Os outros arquivos do pacote precisam estar na mesma pasta (zip extraido).
if not exist "%~dp0iniciar.ps1" goto :nao_extraido
if not exist "%~dp0docker-compose.yml" goto :nao_extraido
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0iniciar.ps1" -SemInternet
if errorlevel 1 goto :erro
echo.
echo Tudo certo. Pode fechar esta janela: o sistema continua rodando.
timeout /t 15
exit /b 0

:nao_extraido
echo.
echo ============================================================
echo   Voce abriu este arquivo DE DENTRO do .zip.
echo.
echo   1. Feche esta janela.
echo   2. Clique com o botao direito no WEGSelection-Apresentacao.zip
echo      e escolha "Extrair tudo...".
echo   3. Abra a pasta extraida e de dois cliques no INICIAR.
echo ============================================================
echo.
pause
exit /b 1

:erro
echo.
echo Deu erro: leia a mensagem em vermelho acima.
pause
exit /b 1

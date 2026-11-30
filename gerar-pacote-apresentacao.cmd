@echo off
rem Gera WEGSelection-Apresentacao.zip (ao lado da pasta do back): arquivo pequeno,
rem que baixa o sistema do Docker Hub em outro PC com Docker Desktop. Veja docker/pacote/LEIA-ME.txt.
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0docker\gerar-pacote.ps1" %*
pause

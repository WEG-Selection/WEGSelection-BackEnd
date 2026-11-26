@echo off
rem Gera WEGSelection-Apresentacao.zip (ao lado da pasta do back): um arquivo so,
rem que roda o sistema em outro PC com Docker Desktop. Veja docker/pacote/LEIA-ME.txt.
rem Outra branch do front: gerar-pacote-apresentacao.cmd -FrontRamo main
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0docker\gerar-pacote.ps1" %*
pause

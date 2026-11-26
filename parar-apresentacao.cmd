@echo off
rem Para os containers da apresentacao do WEG Selection (os dados ficam guardados).
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0docker\apresentacao.ps1" -Parar
pause

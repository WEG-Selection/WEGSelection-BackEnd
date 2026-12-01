@echo off
rem Sobe o WEG Selection local (ambiente de desenvolvimento), liberando as portas 3000, 8080 e 8025.
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0docker\iniciar-dev.ps1"
if errorlevel 1 pause

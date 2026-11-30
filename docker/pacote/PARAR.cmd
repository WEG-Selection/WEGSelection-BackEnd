@echo off
rem WEG Selection: desliga o sistema.
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0iniciar.ps1" -Parar
pause

@echo off
rem WEG Selection: inicia o sistema com o banco local (funciona sem internet).
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0iniciar.ps1" -SemInternet
pause

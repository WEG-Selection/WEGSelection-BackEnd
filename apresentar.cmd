@echo off
rem Sobe o WEG Selection (front + back) no Docker e abre o navegador.
rem Opcoes: -BancoLocal (sem internet), -Atualizar (depois de um merge), -FrontLocal
rem Exemplo: apresentar.cmd -BancoLocal
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0docker\apresentacao.ps1" %*
pause

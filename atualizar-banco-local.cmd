@echo off
rem Atualiza o banco local da apresentacao (plano B, sem internet) com os dados atuais do Neon.
rem Depois rode gerar-pacote-apresentacao.cmd para levar os dados novos no pacote.
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0docker\atualizar-banco-local.ps1"
pause

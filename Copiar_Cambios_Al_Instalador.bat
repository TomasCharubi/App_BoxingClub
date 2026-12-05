@echo off
chcp 65001 >nul
title Generar Instalador - Yguana Boxing Club

powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0App-Yguana\armar_instalador.ps1"

if %ERRORLEVEL% NEQ 0 (
    echo.
    echo [ERROR] Ocurrio un problema al generar el instalador. Revisa el mensaje de arriba.
) else (
    echo.
    echo Ya podes llevar "App-Yguana\Instalador\Instalar_Yguana_Boxing_Club.exe" a otra PC.
)
pause

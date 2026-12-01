@echo off
title Actualizar Cambios en el Instalador
echo =======================================================
echo Copiando ultimos cambios de NetBeans al Instalador...
echo =======================================================

copy /Y "target\app-poli-1.0-SNAPSHOT.jar" "App-poli\build_installer\AppPolideportivo\app\App_Polideportivo_protected.jar"
copy /Y "App-poli\lib\mysql-connector-j-9.3.0.jar" "App-poli\build_installer\AppPolideportivo\app\lib\mysql-connector-j-9.3.0.jar"

if %ERRORLEVEL% EQU 0 (
    echo.
    echo [OK] Archivos actualizados correctamente.
    echo Ahora puedes abrir Inno Setup y compilar el instalador.
) else (
    echo.
    echo [ERROR] No se pudo copiar el archivo. Asegurate de haber hecho "Clean and Build" en NetBeans primero.
)
pause

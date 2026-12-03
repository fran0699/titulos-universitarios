@echo off
cd /d "%~dp0"

title Titulos Universitarios - Modo Demo

echo ========================================
echo       TITULOS UNIVERSITARIOS
echo          MODO DEMOSTRACION
echo ========================================
echo.

powershell -NoProfile -ExecutionPolicy Bypass -Command "$secure = Read-Host 'Introduce la contrasena de PostgreSQL' -AsSecureString; $env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', $secure).Password; & .\mvnw.cmd '-Dspring-boot.run.profiles=demo' spring-boot:run"

echo.
echo Aplicacion detenida.
pause

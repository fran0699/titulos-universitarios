@echo off
cd /d "%~dp0"

title Titulos Universitarios - Modo Oficial

echo ========================================
echo       TITULOS UNIVERSITARIOS
echo            MODO OFICIAL
echo ========================================
echo.

powershell -NoProfile -ExecutionPolicy Bypass -Command "$secure = Read-Host 'Introduce la contrasena de PostgreSQL' -AsSecureString; $env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', $secure).Password; & .\mvnw.cmd spring-boot:run"

echo.
echo Aplicacion detenida.
pause

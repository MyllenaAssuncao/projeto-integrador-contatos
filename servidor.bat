@echo off
cd /d "%~dp0"
if not exist out\Servidor.class call compilar.bat
java -cp out Servidor
pause

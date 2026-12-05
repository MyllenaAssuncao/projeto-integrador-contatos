@echo off
cd /d "%~dp0"
if not exist out\Cliente.class call compilar.bat
java -cp out Cliente %*
pause

@echo off
cd /d "%~dp0"
where javac >nul 2>nul
if errorlevel 1 (
  echo Java JDK nao encontrado. Instale o JDK 17 ou 21 e tente de novo.
  pause
  exit /b 1
)
if not exist out mkdir out
javac -encoding UTF-8 -d out src\*.java
if errorlevel 1 (
  echo Erro na compilacao.
  pause
  exit /b 1
)
echo Compilado com sucesso.

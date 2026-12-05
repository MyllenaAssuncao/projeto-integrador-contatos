@echo off
rem Use somente se a pasta certs sumir ou se o servidor rodar em outro computador.
rem Para outro computador, passe o IP do servidor: gerar-certificados.bat 192.168.0.10
cd /d "%~dp0"
set SENHA=pi3-seguranca
set EXTRA=
if not "%~1"=="" set EXTRA=,ip:%~1
if not exist certs mkdir certs
del /q certs\servidor.p12 certs\servidor.cer certs\truststore.p12 2>nul
keytool -genkeypair -alias servidor -keyalg RSA -keysize 2048 -validity 3650 -startdate -2d -dname "CN=localhost, OU=Projeto Integrador, O=PUC Goias, C=BR" -ext "SAN=dns:localhost,ip:127.0.0.1%EXTRA%" -keystore certs\servidor.p12 -storetype PKCS12 -storepass %SENHA%
if errorlevel 1 goto erro
keytool -exportcert -alias servidor -file certs\servidor.cer -keystore certs\servidor.p12 -storetype PKCS12 -storepass %SENHA%
if errorlevel 1 goto erro
keytool -importcert -alias servidor -file certs\servidor.cer -keystore certs\truststore.p12 -storetype PKCS12 -storepass %SENHA% -noprompt
if errorlevel 1 goto erro
echo Certificados gerados na pasta certs.
pause
exit /b 0
:erro
echo Erro ao gerar os certificados. Confira se o JDK esta instalado.
pause
exit /b 1

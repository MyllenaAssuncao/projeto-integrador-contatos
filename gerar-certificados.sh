#!/bin/sh
# Gera os certificados do projeto (use só se os arquivos da pasta certs sumirem
# ou se o servidor for rodar em outro computador: passe o IP, ex.: ./gerar-certificados.sh 192.168.0.10)
cd "$(dirname "$0")" || exit 1
SENHA="pi3-seguranca"
EXTRA=""
[ -n "$1" ] && EXTRA=",ip:$1"
mkdir -p certs
rm -f certs/servidor.p12 certs/servidor.cer certs/truststore.p12
keytool -genkeypair -alias servidor -keyalg RSA -keysize 2048 -validity 3650 -startdate -2d \
  -dname "CN=localhost, OU=Projeto Integrador, O=PUC Goias, C=BR" \
  -ext "SAN=dns:localhost,ip:127.0.0.1$EXTRA" \
  -keystore certs/servidor.p12 -storetype PKCS12 -storepass "$SENHA" || exit 1
keytool -exportcert -alias servidor -file certs/servidor.cer \
  -keystore certs/servidor.p12 -storetype PKCS12 -storepass "$SENHA" || exit 1
keytool -importcert -alias servidor -file certs/servidor.cer \
  -keystore certs/truststore.p12 -storetype PKCS12 -storepass "$SENHA" -noprompt || exit 1
echo "Certificados gerados na pasta certs."

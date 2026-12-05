#!/bin/sh
cd "$(dirname "$0")" || exit 1
[ -f out/Servidor.class ] || ./compilar.sh || exit 1
java -cp out Servidor

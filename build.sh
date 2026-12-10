#!/usr/bin/env bash
# Compila o PassGuardian para a pasta bin/ (compatível com Java 8).
set -euo pipefail

cd "$(dirname "$0")"

rm -rf bin
mkdir -p bin

if javac --help 2>&1 | grep -q -- "--release"; then
    # JDK 9 ou superior: restringe bytecode e APIs ao Java 8.
    OPCOES_COMPILACAO=(--release 8 -Xlint:-options)
else
    # JDK 8: compila direto com o próprio Java 8.
    OPCOES_COMPILACAO=(-source 1.8 -target 1.8)
fi

find src -name '*.java' -print0 \
    | xargs -0 javac "${OPCOES_COMPILACAO[@]}" -encoding UTF-8 \
        -cp "lib/mysql-connector-j-8.4.0.jar" \
        -d bin

echo "Build concluído em bin/."

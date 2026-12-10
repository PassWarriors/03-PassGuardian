#!/usr/bin/env bash
# Compila e executa os testes de fumaça (compatíveis com Java 8).
set -euo pipefail

cd "$(dirname "$0")"

./build.sh

rm -rf bin-test
mkdir -p bin-test

if javac --help 2>&1 | grep -q -- "--release"; then
    OPCOES_COMPILACAO=(--release 8 -Xlint:-options)
else
    OPCOES_COMPILACAO=(-source 1.8 -target 1.8)
fi

find test -name '*.java' -print0 \
    | xargs -0 javac "${OPCOES_COMPILACAO[@]}" -encoding UTF-8 \
        -cp "bin:lib/mysql-connector-j-8.4.0.jar" \
        -d bin-test

java -cp "bin-test:bin:lib/mysql-connector-j-8.4.0.jar" \
    br.com.passwarriors.passguardian.TesteFumaca

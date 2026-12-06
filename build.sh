#!/usr/bin/env bash
# Compila o PassGuardian para a pasta bin/.
set -euo pipefail

cd "$(dirname "$0")"

rm -rf bin
mkdir -p bin

find src -name '*.java' -print0 \
    | xargs -0 javac -encoding UTF-8 \
        -cp "lib/mysql-connector-j-8.4.0.jar" \
        -d bin

echo "Build concluído em bin/."

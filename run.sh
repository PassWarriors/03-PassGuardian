#!/usr/bin/env bash
# Executa o PassGuardian usando as classes compiladas em bin/.
set -euo pipefail

cd "$(dirname "$0")"

if [[ ! -f "bin/br/com/passwarriors/passguardian/principal/Principal.class" ]]; then
    echo "Projeto não compilado. Execute ./build.sh primeiro." >&2
    exit 1
fi

exec java -cp "bin:lib/mysql-connector-j-8.4.0.jar" \
    br.com.passwarriors.passguardian.principal.Principal

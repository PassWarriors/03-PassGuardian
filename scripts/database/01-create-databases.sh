#!/usr/bin/env bash
# ============================================================
# PASSGUARDIAN — criação dos bancos
#
# Objetivo:
# - criar o banco da aplicação (padrão: passguardian);
# - criar o banco de testes (padrão: passguardian_test);
# - usar utf8mb4/utf8mb4_unicode_ci;
# - não remover bancos nem dados existentes.
#
# Pré-requisito:
# - cliente mysql instalado;
# - acesso administrativo ao MySQL (socket, root local ou
#   MYSQL_ADMIN_USER/MYSQL_ADMIN_PASSWORD).
#
# Variáveis:
# - PASSGUARDIAN_DB_NAME        (padrão: nome da URL ou passguardian)
# - PASSGUARDIAN_TEST_DB_NAME   (padrão: nome da URL de teste ou passguardian_test)
#
# Uso:
#   ./scripts/database/01-create-databases.sh
#   ./scripts/database/01-create-databases.sh --without-test
# ============================================================

set -euo pipefail

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=common.sh
source "$SCRIPT_DIR/common.sh"

CREATE_TEST=1
for arg in "$@"; do
    case "$arg" in
        --without-test) CREATE_TEST=0 ;;
        -h|--help)
            sed -n '2,26p' "$0" | sed 's/^# \{0,1\}//'
            exit 0
            ;;
        *) fail "argumento desconhecido: $arg" ;;
    esac
done

require_command mysql
init_config

log "criando banco da aplicação: $APP_DB"
mysql_admin <<SQL
CREATE DATABASE IF NOT EXISTS \`$APP_DB\`
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
SQL

if [[ "$CREATE_TEST" -eq 1 ]]; then
    log "criando banco de testes: $TEST_DB"
    mysql_admin <<SQL
CREATE DATABASE IF NOT EXISTS \`$TEST_DB\`
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
SQL
fi

for db in "$APP_DB"; do
    exists="$(mysql_admin --batch --skip-column-names --execute \
        "SELECT COUNT(*) FROM information_schema.schemata WHERE schema_name = '$db';")"
    [[ "$exists" == "1" ]] || fail "o banco '$db' não foi encontrado após a criação."
done

if [[ "$CREATE_TEST" -eq 1 ]]; then
    exists="$(mysql_admin --batch --skip-column-names --execute \
        "SELECT COUNT(*) FROM information_schema.schemata WHERE schema_name = '$TEST_DB';")"
    [[ "$exists" == "1" ]] || fail "o banco '$TEST_DB' não foi encontrado após a criação."
fi

log "bancos prontos."

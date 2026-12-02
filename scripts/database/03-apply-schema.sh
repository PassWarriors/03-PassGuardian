#!/usr/bin/env bash
# ============================================================
# PASSGUARDIAN — aplicação do schema
#
# Objetivo:
# - aplicar database/DDL/initial-schema.sql ao banco da
#   aplicação e, opcionalmente, ao banco de testes;
# - validar a presença das cinco tabelas;
# - preservar dados existentes (CREATE TABLE IF NOT EXISTS).
#
# O schema canônico fica em database/DDL/initial-schema.sql.
# Para evoluir um banco já existente, use as migrações de
# database/migrations/ em ordem.
#
# Uso:
#   ./scripts/database/03-apply-schema.sh
#   ./scripts/database/03-apply-schema.sh --without-test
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
            sed -n '2,23p' "$0" | sed 's/^# \{0,1\}//'
            exit 0
            ;;
        *) fail "argumento desconhecido: $arg" ;;
    esac
done

require_command mysql
init_config

[[ -f "$SCHEMA_FILE" ]] \
    || fail "schema não encontrado em $SCHEMA_FILE."

apply_and_verify() {
    local db="$1"
    local count

    log "aplicando schema em '$db' ..."
    apply_schema_to "$db"

    count="$(schema_table_count "$db")"
    if [[ "$count" != "5" ]]; then
        fail "o banco '$db' deveria ter 5 tabelas do PASSGUARDIAN, mas tem $count."
    fi
    log "schema aplicado em '$db' (5 tabelas)."
}

apply_and_verify "$APP_DB"

if [[ "$CREATE_TEST" -eq 1 ]]; then
    apply_and_verify "$TEST_DB"
fi

log "schema pronto."

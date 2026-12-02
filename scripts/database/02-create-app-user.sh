#!/usr/bin/env bash
# ============================================================
# PASSGUARDIAN — criação do usuário da aplicação
#
# Objetivo:
# - criar/atualizar o usuário DML usado pela aplicação;
# - conceder apenas SELECT, INSERT, UPDATE e DELETE;
# - conceder acesso ao banco da aplicação e, opcionalmente,
#   ao banco de testes;
# - nunca usar root como usuário da aplicação.
#
# O usuário recebe privilégios apenas DML. DDL continua sendo
# executado pelo administrador, via 03-apply-schema.sh.
#
# Variáveis obrigatórias:
# - PASSGUARDIAN_DB_USER
# - PASSGUARDIAN_DB_PASSWORD
#
# Variáveis opcionais:
# - PASSGUARDIAN_DB_HOSTS (padrão: "localhost 127.0.0.1")
#
# Uso:
#   ./scripts/database/02-create-app-user.sh
#   ./scripts/database/02-create-app-user.sh --without-test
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
            sed -n '2,28p' "$0" | sed 's/^# \{0,1\}//'
            exit 0
            ;;
        *) fail "argumento desconhecido: $arg" ;;
    esac
done

require_command mysql
init_config
require_app_credentials

read -r -a HOSTS <<< "$APP_HOSTS"
[[ ${#HOSTS[@]} -gt 0 ]] || fail "PASSGUARDIAN_DB_HOSTS está vazio."

for host in "${HOSTS[@]}"; do
    validate_host "$host"
done

USER_SQL="$(sql_escape "$APP_USER")"
PASSWORD_SQL="$(sql_escape "$APP_PASSWORD")"
TEMP_SQL="$(mktemp "${TMPDIR:-/tmp}/passguardian-user.XXXXXX")"
chmod 600 "$TEMP_SQL"

cleanup() {
    rm -f "$TEMP_SQL"
}
trap cleanup EXIT

{
    for host in "${HOSTS[@]}"; do
        HOST_SQL="$(sql_escape "$host")"
        printf "CREATE USER IF NOT EXISTS '%s'@'%s' IDENTIFIED BY '%s';\n" \
            "$USER_SQL" "$HOST_SQL" "$PASSWORD_SQL"
        printf "ALTER USER '%s'@'%s' IDENTIFIED BY '%s';\n" \
            "$USER_SQL" "$HOST_SQL" "$PASSWORD_SQL"
        printf "GRANT SELECT, INSERT, UPDATE, DELETE ON \`%s\`.* TO '%s'@'%s';\n" \
            "$APP_DB" "$USER_SQL" "$HOST_SQL"
        if [[ "$CREATE_TEST" -eq 1 ]]; then
            printf "GRANT SELECT, INSERT, UPDATE, DELETE ON \`%s\`.* TO '%s'@'%s';\n" \
                "$TEST_DB" "$USER_SQL" "$HOST_SQL"
        fi
    done
} > "$TEMP_SQL"

log "criando/atualizando usuário '$APP_USER' para: ${HOSTS[*]}"
mysql_admin < "$TEMP_SQL"

for host in "${HOSTS[@]}"; do
    found="$(mysql_admin --batch --skip-column-names --execute \
        "SELECT COUNT(*) FROM mysql.user WHERE user = '$USER_SQL' AND host = '$(sql_escape "$host")';")"
    [[ "$found" == "1" ]] \
        || fail "usuário '$APP_USER'@'$host' não encontrado após a criação."
done

log "usuário DML pronto. Privilégios: SELECT, INSERT, UPDATE, DELETE."

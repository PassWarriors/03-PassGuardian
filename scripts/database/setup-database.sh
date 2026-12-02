#!/usr/bin/env bash
# ============================================================
# PASSGUARDIAN — criação completa do banco de dados
#
# Executa, em ordem:
#   01-create-databases.sh  -> bancos app e teste
#   02-create-app-user.sh   -> usuário DML e grants
#   03-apply-schema.sh      -> schema canônico e validação
#
# O schema canônico é database/DDL/initial-schema.sql. O processo
# é idempotente: não remove bancos, tabelas, usuários ou dados.
#
# Acesso administrativo:
# - banco do sistema: use socket/root local ou defina
#   MYSQL_ADMIN_USER e MYSQL_ADMIN_PASSWORD;
# - instância isolada: use --isolated. Ela é iniciada em
#   127.0.0.1:3307, com root sem senha, apenas para
#   desenvolvimento local.
#
# Variáveis obrigatórias (no .env ou no ambiente):
#   PASSGUARDIAN_DB_USER
#   PASSGUARDIAN_DB_PASSWORD
#
# Uso:
#   ./scripts/database/setup-database.sh
#   ./scripts/database/setup-database.sh --isolated
#   ./scripts/database/setup-database.sh --without-test
# ============================================================

set -euo pipefail

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=common.sh
source "$SCRIPT_DIR/common.sh"

ISOLATED=0
CREATE_TEST=1

for arg in "$@"; do
    case "$arg" in
        --isolated) ISOLATED=1 ;;
        --without-test) CREATE_TEST=0 ;;
        -h|--help)
            sed -n '2,30p' "$0" | sed 's/^# \{0,1\}//'
            exit 0
            ;;
        *) fail "argumento desconhecido: $arg" ;;
    esac
done

if [[ "$ISOLATED" -eq 1 ]]; then
    "$SCRIPT_DIR/00-start-isolated-mysql.sh"

    export MYSQL_ADMIN_USER=root
    export MYSQL_ADMIN_SOCKET="$(iso_socket)"
    unset MYSQL_ADMIN_PASSWORD
    unset MYSQL_ADMIN_HOST
    unset MYSQL_ADMIN_PORT

    log "usando a instância isolada em $(iso_socket)."
fi

init_config
require_app_credentials

ARGS=()
if [[ "$CREATE_TEST" -eq 0 ]]; then
    ARGS+=(--without-test)
fi

"$SCRIPT_DIR/01-create-databases.sh" "${ARGS[@]}"
"$SCRIPT_DIR/02-create-app-user.sh" "${ARGS[@]}"
"$SCRIPT_DIR/03-apply-schema.sh" "${ARGS[@]}"

log "banco pronto: $APP_DB"
if [[ "$CREATE_TEST" -eq 1 ]]; then
    log "banco de testes pronto: $TEST_DB"
fi

if [[ "$ISOLATED" -eq 1 ]]; then
    PORT="$(iso_port)"
    log "a URL do .env precisa apontar para 127.0.0.1:$PORT."
    printf '\nSugestão para .env:\n'
    printf 'PASSGUARDIAN_DB_URL="jdbc:mysql://127.0.0.1:%s/%s?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8"\n' \
        "$PORT" "$APP_DB"
    printf 'PASSGUARDIAN_DB_USER="%s"\n' "$APP_USER"
    printf 'PASSGUARDIAN_DB_PASSWORD="<a senha definida no .env>"\n'

    if [[ "$CREATE_TEST" -eq 1 ]]; then
        printf '\nSugestão para .env.test:\n'
        printf 'PASSGUARDIAN_TEST_DB_URL="jdbc:mysql://127.0.0.1:%s/%s?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8"\n' \
            "$PORT" "$TEST_DB"
        printf 'PASSGUARDIAN_TEST_DB_USER="%s"\n' "$APP_USER"
        printf 'PASSGUARDIAN_TEST_DB_PASSWORD="<a senha definida no .env.test>"\n'
    fi
fi

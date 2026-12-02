#!/usr/bin/env bash
# ============================================================
# PASSGUARDIAN — instância MySQL isolada (desenvolvimento)
#
# Objetivo:
# - inicializar e iniciar uma instância MySQL 8 própria, sem
#   instalar pacotes, sem usar sudo e sem tocar no MySQL do sistema;
# - deixar o banco disponível em 127.0.0.1 na porta 3307.
#
# A instância usa root sem senha e só escuta em localhost. Isso é
# aceitável apenas para desenvolvimento/teste local. Não use em
# produção.
#
# Por padrão, os dados ficam em /tmp (permitido pelo AppArmor do
# Ubuntu); a instância é efêmera. Em sistemas sem essa restrição,
# defina PASSGUARDIAN_MYSQL_DATA_DIR para um diretório persistente.
#
# Variáveis opcionais:
# - PASSGUARDIAN_MYSQL_DATA_DIR  (padrão: ${TMPDIR:-/tmp}/passguardian-mysql-$UID/data)
# - PASSGUARDIAN_MYSQL_RUN_DIR   (padrão: ${TMPDIR:-/tmp}/passguardian-mysql-$UID/run)
# - PASSGUARDIAN_MYSQL_SOCKET    (padrão: <run>/mysql.sock)
# - PASSGUARDIAN_MYSQL_PORT      (padrão: 3307)
# - PASSGUARDIAN_MYSQL_BASEDIR   (opcional; repassado ao mysqld)
#
# Uso:
#   ./scripts/database/00-start-isolated-mysql.sh
#   ./scripts/database/00-start-isolated-mysql.sh --help
# ============================================================

set -euo pipefail

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=common.sh
source "$SCRIPT_DIR/common.sh"

if [[ "${1:-}" == "--help" || "${1:-}" == "-h" ]]; then
    sed -n '2,30p' "$0" | sed 's/^# \{0,1\}//'
    exit 0
fi

require_command mysqld
require_command mysqladmin

DATA_DIR="$(iso_data_dir)"
RUN_DIR="$(iso_run_dir)"
SOCKET="$(iso_socket)"
PORT="$(iso_port)"
PID_FILE="$(iso_pid_file)"
LOG_FILE="$(iso_log_file)"
INIT_LOG="$RUN_DIR/init.log"
STDOUT_LOG="$RUN_DIR/stdout.log"

mkdir -p "$DATA_DIR" "$RUN_DIR"
chmod 700 "$DATA_DIR" "$RUN_DIR"

if mysqladmin --no-defaults --socket="$SOCKET" -u root ping >/dev/null 2>&1; then
    log "instância isolada já está em execução."
    printf 'socket: %s\nporta:  %s\n' "$SOCKET" "$PORT"
    exit 0
fi

EXTRA_ARGS=()
if [[ -n "${PASSGUARDIAN_MYSQL_BASEDIR:-}" ]]; then
    EXTRA_ARGS+=(--basedir="$PASSGUARDIAN_MYSQL_BASEDIR")
fi
if [[ "$(id -u)" -eq 0 ]]; then
    EXTRA_ARGS+=(--user=root)
    log "atenção: mysqld será iniciado como root nesta instância isolada."
fi

if [[ ! -d "$DATA_DIR/mysql" ]]; then
    log "inicializando diretório de dados em $DATA_DIR ..."
    if ! mysqld --no-defaults --initialize-insecure \
            "${EXTRA_ARGS[@]}" \
            --datadir="$DATA_DIR" \
            --log-error="$INIT_LOG"; then
        log "falha na inicialização. Últimas linhas de $INIT_LOG:"
        tail -n 20 "$INIT_LOG" >&2 || true
        exit 1
    fi
fi

log "iniciando mysqld em 127.0.0.1:$PORT ..."
nohup mysqld --no-defaults \
    "${EXTRA_ARGS[@]}" \
    --datadir="$DATA_DIR" \
    --socket="$SOCKET" \
    --port="$PORT" \
    --bind-address=127.0.0.1 \
    --pid-file="$PID_FILE" \
    --log-error="$LOG_FILE" \
    --mysqlx=0 \
    >"$STDOUT_LOG" 2>&1 &

for _ in $(seq 1 60); do
    if mysqladmin --no-defaults --socket="$SOCKET" -u root ping >/dev/null 2>&1; then
        log "instância isolada pronta."
        printf 'socket: %s\nporta:  %s\nroot:   sem senha (somente local)\n' "$SOCKET" "$PORT"
        printf '\nPara usar os scripts seguintes:\n'
        printf '  export MYSQL_ADMIN_USER=root\n'
        printf '  export MYSQL_ADMIN_SOCKET=%q\n' "$SOCKET"
        exit 0
    fi
    sleep 1
done

log "a instância não respondeu em 60 segundos. Últimas linhas de $LOG_FILE:"
tail -n 30 "$LOG_FILE" >&2 || true
exit 1

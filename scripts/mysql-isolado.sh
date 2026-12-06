#!/usr/bin/env bash
# Inicia ou para uma instância MySQL isolada em 127.0.0.1:3307.
#
# Uso:
#   ./scripts/mysql-isolado.sh start
#   ./scripts/mysql-isolado.sh stop
#
# A instância usa root sem senha e grava os dados em /tmp. É apenas
# para desenvolvimento local; não use em produção.
set -euo pipefail

DATA_DIR="${PASSGUARDIAN_MYSQL_DATA_DIR:-${TMPDIR:-/tmp}/passguardian-mysql-$UID/data}"
RUN_DIR="${PASSGUARDIAN_MYSQL_RUN_DIR:-${TMPDIR:-/tmp}/passguardian-mysql-$UID/run}"
SOCKET="$RUN_DIR/mysql.sock"
PORT="${PASSGUARDIAN_MYSQL_PORT:-3307}"
PID_FILE="$RUN_DIR/mysql.pid"
LOG_FILE="$RUN_DIR/mysql.log"
INIT_LOG="$RUN_DIR/init.log"

acao="${1:-start}"

exigir_comandos() {
    command -v mysqld >/dev/null 2>&1 || {
        echo "mysqld não encontrado. Instale o MySQL Server 8." >&2
        exit 1
    }
    command -v mysqladmin >/dev/null 2>&1 || {
        echo "mysqladmin não encontrado. Instale o MySQL Client 8." >&2
        exit 1
    }
}

iniciar() {
    exigir_comandos
    mkdir -p "$DATA_DIR" "$RUN_DIR"
    chmod 700 "$DATA_DIR" "$RUN_DIR"

    if mysqladmin --no-defaults --socket="$SOCKET" -u root ping >/dev/null 2>&1; then
        echo "MySQL isolado já está em execução em 127.0.0.1:$PORT"
        return
    fi

    local extra=()
    if [[ "$(id -u)" -eq 0 ]]; then
        extra+=(--user=root)
    fi

    if [[ ! -d "$DATA_DIR/mysql" ]]; then
        echo "Inicializando o diretório de dados em $DATA_DIR ..."
        mysqld --no-defaults --initialize-insecure \
            "${extra[@]}" \
            --datadir="$DATA_DIR" \
            --log-error="$INIT_LOG"
    fi

    echo "Iniciando o MySQL isolado em 127.0.0.1:$PORT ..."
    nohup mysqld --no-defaults \
        "${extra[@]}" \
        --datadir="$DATA_DIR" \
        --socket="$SOCKET" \
        --port="$PORT" \
        --bind-address=127.0.0.1 \
        --pid-file="$PID_FILE" \
        --log-error="$LOG_FILE" \
        --mysqlx=0 \
        >"$RUN_DIR/stdout.log" 2>&1 &

    for _ in $(seq 1 60); do
        if mysqladmin --no-defaults --socket="$SOCKET" -u root ping >/dev/null 2>&1; then
            echo "MySQL isolado pronto em 127.0.0.1:$PORT (root sem senha)."
            return
        fi
        sleep 1
    done

    echo "O MySQL isolado não respondeu em 60 segundos." >&2
    tail -n 30 "$LOG_FILE" >&2 || true
    exit 1
}

parar() {
    exigir_comandos

    if ! mysqladmin --no-defaults --socket="$SOCKET" -u root ping >/dev/null 2>&1; then
        echo "O MySQL isolado já está parado."
        return
    fi

    echo "Parando o MySQL isolado ..."
    mysqladmin --no-defaults --socket="$SOCKET" -u root shutdown
    echo "MySQL isolado parado."
}

case "$acao" in
    start) iniciar ;;
    stop) parar ;;
    *)
        echo "Uso: $0 {start|stop}" >&2
        exit 1
        ;;
esac

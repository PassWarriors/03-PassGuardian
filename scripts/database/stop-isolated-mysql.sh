#!/usr/bin/env bash
# ============================================================
# PASSGUARDIAN — parada da instância MySQL isolada
#
# Desliga apenas a instância iniciada por
# 00-start-isolated-mysql.sh. Não remove dados e não toca no
# MySQL do sistema.
#
# Uso:
#   ./scripts/database/stop-isolated-mysql.sh
# ============================================================

set -euo pipefail

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=common.sh
source "$SCRIPT_DIR/common.sh"

SOCKET="$(iso_socket)"

if ! command -v mysqladmin >/dev/null 2>&1; then
    fail "comando 'mysqladmin' não encontrado."
fi

if ! mysqladmin --no-defaults --socket="$SOCKET" -u root ping >/dev/null 2>&1; then
    log "a instância isolada não está em execução."
    exit 0
fi

log "desligando a instância isolada ..."
mysqladmin --no-defaults --socket="$SOCKET" -u root shutdown

for _ in $(seq 1 30); do
    if ! mysqladmin --no-defaults --socket="$SOCKET" -u root ping >/dev/null 2>&1; then
        log "instância isolada desligada."
        exit 0
    fi
    sleep 1
done

fail "a instância não desligou em 30 segundos."

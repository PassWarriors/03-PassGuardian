#!/usr/bin/env bash
# ============================================================
# PASSGUARDIAN — funções compartilhadas dos scripts de banco
#
# Este arquivo não deve ser executado diretamente. Os scripts
# 00..03 e setup-database.sh fazem `source` dele.
#
# Responsabilidades:
# - localizar a raiz do repositório;
# - carregar .env e .env.test sem sobrescrever variáveis já
#   definidas no ambiente;
# - validar nomes de banco/usuário;
# - montar o cliente mysql administrativo com socket ou TCP.
#
# Nenhuma senha é impressa. O schema canônico permanece em
# database/DDL/initial-schema.sql.
# ============================================================

if [[ -n "${PASSGUARDIAN_COMMON_LOADED:-}" ]]; then
    return 0
fi
PASSGUARDIAN_COMMON_LOADED=1

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd -- "$SCRIPT_DIR/../.." && pwd)"
SCHEMA_FILE="${PASSGUARDIAN_SCHEMA_FILE:-$REPO_ROOT/database/DDL/initial-schema.sql}"

log() {
    printf '[passguardian] %s\n' "$*" >&2
}

fail() {
    printf '[passguardian] ERRO: %s\n' "$*" >&2
    exit 1
}

require_command() {
    command -v "$1" >/dev/null 2>&1 \
        || fail "comando '$1' não encontrado. Instale o cliente/servidor MySQL 8."
}

# Lê um arquivo .env simples sem executar o conteúdo. Variáveis já
# presentes no ambiente têm precedência; aspas simples/duplas externas
# são removidas.
load_env_file() {
    local file="$1"
    local line key value

    [[ -f "$file" ]] || return 0

    while IFS= read -r line || [[ -n "$line" ]]; do
        line="${line%$'\r'}"
        line="${line#"${line%%[![:space:]]*}"}"

        [[ -z "$line" || "$line" == \#* ]] && continue
        [[ "$line" == export\ * ]] && line="${line#export }"
        [[ "$line" == *=* ]] || continue

        key="${line%%=*}"
        value="${line#*=}"

        [[ "$key" =~ ^[A-Za-z_][A-Za-z0-9_]*$ ]] || continue

        if [[ "$value" == \"*\" && "$value" == *\" && ${#value} -ge 2 ]]; then
            value="${value:1:${#value}-2}"
        elif [[ "$value" == \'*\' && "$value" == *\' && ${#value} -ge 2 ]]; then
            value="${value:1:${#value}-2}"
        fi

        if [[ -z "${!key+x}" ]]; then
            export "$key=$value"
        fi
    done < "$file"
}

load_env() {
    load_env_file "$REPO_ROOT/.env"
    load_env_file "$REPO_ROOT/.env.test"
}

db_name_from_url() {
    local url="$1"
    local rest

    rest="${url#jdbc:mysql://}"
    [[ "$rest" != "$url" ]] || return 1
    rest="${rest%%\?*}"
    rest="${rest##*/}"
    [[ -n "$rest" && "$rest" != *:* ]] || return 1
    printf '%s' "$rest"
}

validate_db_name() {
    local name="$1"
    local label="${2:-banco}"

    [[ "$name" =~ ^[A-Za-z0-9_]+$ ]] \
        || fail "nome inválido para $label: '$name'. Use apenas letras, números e _."
}

validate_host() {
    [[ "$1" =~ ^[A-Za-z0-9_.:%-]+$ ]] \
        || fail "host inválido para o usuário da aplicação: '$1'."
}

init_config() {
    local url_db

    load_env

    if [[ -z "${PASSGUARDIAN_DB_NAME:-}" && -n "${PASSGUARDIAN_DB_URL:-}" ]]; then
        url_db="$(db_name_from_url "$PASSGUARDIAN_DB_URL" || true)"
        [[ -n "$url_db" ]] && PASSGUARDIAN_DB_NAME="$url_db"
    fi

    if [[ -z "${PASSGUARDIAN_TEST_DB_NAME:-}" && -n "${PASSGUARDIAN_TEST_DB_URL:-}" ]]; then
        url_db="$(db_name_from_url "$PASSGUARDIAN_TEST_DB_URL" || true)"
        [[ -n "$url_db" ]] && PASSGUARDIAN_TEST_DB_NAME="$url_db"
    fi

    APP_DB="${PASSGUARDIAN_DB_NAME:-passguardian}"
    TEST_DB="${PASSGUARDIAN_TEST_DB_NAME:-passguardian_test}"
    APP_USER="${PASSGUARDIAN_DB_USER:-}"
    APP_PASSWORD="${PASSGUARDIAN_DB_PASSWORD:-}"
    APP_HOSTS="${PASSGUARDIAN_DB_HOSTS:-localhost 127.0.0.1}"

    validate_db_name "$APP_DB" "banco da aplicação"
    validate_db_name "$TEST_DB" "banco de testes"

    [[ "$APP_DB" != "$TEST_DB" ]] \
        || fail "o banco de testes deve ser diferente do banco da aplicação ('$APP_DB')."
}

require_app_credentials() {
    [[ -n "$APP_USER" ]] \
        || fail "defina PASSGUARDIAN_DB_USER no .env ou no ambiente."
    [[ -n "$APP_PASSWORD" ]] \
        || fail "defina PASSGUARDIAN_DB_PASSWORD no .env ou no ambiente."
    [[ "$APP_USER" != "root" ]] \
        || fail "a aplicação não pode usar o usuário root do MySQL."
    [[ "$APP_USER" =~ ^[A-Za-z0-9_]+$ ]] \
        || fail "nome inválido para o usuário da aplicação: '$APP_USER'."
    [[ "$APP_USER" != "mysql" && "$APP_USER" != "mysql.sys" && "$APP_USER" != "mysql.session" ]] \
        || fail "o usuário '$APP_USER' é reservado pelo MySQL."
}

# Escapa valores para literais SQL entre aspas simples.
sql_escape() {
    local value="$1"
    value="${value//\\/\\\\}"
    value="${value//\'/\'\'}"
    printf '%s' "$value"
}

# Escapa valores para arquivo de opções do MySQL (entre aspas duplas).
cnf_value() {
    local value="$1"
    value="${value//\\/\\\\}"
    value="${value//\"/\\\"}"
    printf '"%s"' "$value"
}

# Executa o cliente mysql com credenciais administrativas.
#
# Variáveis:
# - MYSQL_ADMIN_USER      (padrão: root)
# - MYSQL_ADMIN_PASSWORD  (opcional; usa arquivo temporário 0600)
# - MYSQL_ADMIN_SOCKET    (opcional; tem precedência)
# - MYSQL_ADMIN_HOST      (padrão: 127.0.0.1, quando não há socket)
# - MYSQL_ADMIN_PORT      (padrão: 3306, quando não há socket)
mysql_admin() {
    local admin_user="${MYSQL_ADMIN_USER:-root}"
    local args=()
    local cnf=""
    local status=0

    if [[ -n "${MYSQL_ADMIN_PASSWORD:-}" ]]; then
        [[ "$MYSQL_ADMIN_PASSWORD" != *$'\n'* ]] \
            || fail "MYSQL_ADMIN_PASSWORD não pode conter quebra de linha."

        cnf="$(mktemp "${TMPDIR:-/tmp}/passguardian-mysql.XXXXXX")" \
            || fail "não foi possível criar arquivo temporário de credenciais."
        chmod 600 "$cnf"

        {
            printf '[client]\n'
            printf 'user=%s\n' "$(cnf_value "$admin_user")"
            if [[ -n "${MYSQL_ADMIN_SOCKET:-}" ]]; then
                printf 'socket=%s\n' "$(cnf_value "$MYSQL_ADMIN_SOCKET")"
                printf 'protocol=socket\n'
            else
                printf 'host=%s\n' "$(cnf_value "${MYSQL_ADMIN_HOST:-127.0.0.1}")"
                printf 'port=%s\n' "${MYSQL_ADMIN_PORT:-3306}"
                printf 'protocol=tcp\n'
            fi
            printf 'password=%s\n' "$(cnf_value "$MYSQL_ADMIN_PASSWORD")"
        } > "$cnf"

        args=(--defaults-file="$cnf")
    else
        args=(--no-defaults --user="$admin_user")
        if [[ -n "${MYSQL_ADMIN_SOCKET:-}" ]]; then
            args+=(--socket="$MYSQL_ADMIN_SOCKET" --protocol=socket)
        else
            args+=(--host="${MYSQL_ADMIN_HOST:-127.0.0.1}"
                   --port="${MYSQL_ADMIN_PORT:-3306}"
                   --protocol=tcp)
        fi
    fi

    mysql "${args[@]}" "$@" || status=$?

    [[ -n "$cnf" ]] && rm -f "$cnf"
    return "$status"
}

admin_ping() {
    mysql_admin --batch --skip-column-names --execute "SELECT 1" >/dev/null 2>&1
}

schema_table_count() {
    local db="$1"
    validate_db_name "$db"

    mysql_admin --batch --skip-column-names --execute \
        "SELECT COUNT(*) FROM information_schema.tables
          WHERE table_schema = '$db'
            AND table_name IN
                ('usuarios', 'cofres', 'categorias', 'credenciais', 'chaves_usuario');"
}

apply_schema_to() {
    local db="$1"
    local temp

    validate_db_name "$db" "banco de destino"
    [[ -f "$SCHEMA_FILE" ]] \
        || fail "schema não encontrado em $SCHEMA_FILE."

    temp="$(mktemp "${TMPDIR:-/tmp}/passguardian-schema.XXXXXX")" \
        || fail "não foi possível criar arquivo temporário para o schema."

    # O schema canônico cria e usa `passguardian`; a substituição permite
    # aplicar o mesmo conteúdo ao banco de testes ou a um nome alternativo.
    sed "s/\`passguardian\`/\`$db\`/g" "$SCHEMA_FILE" > "$temp"

    if ! mysql_admin < "$temp"; then
        rm -f "$temp"
        return 1
    fi

    rm -f "$temp"
}

iso_data_dir() {
    printf '%s' "${PASSGUARDIAN_MYSQL_DATA_DIR:-${TMPDIR:-/tmp}/passguardian-mysql-${UID}/data}"
}

iso_run_dir() {
    printf '%s' "${PASSGUARDIAN_MYSQL_RUN_DIR:-${TMPDIR:-/tmp}/passguardian-mysql-${UID}/run}"
}

iso_socket() {
    printf '%s' "${PASSGUARDIAN_MYSQL_SOCKET:-$(iso_run_dir)/mysql.sock}"
}

iso_port() {
    printf '%s' "${PASSGUARDIAN_MYSQL_PORT:-3307}"
}

iso_pid_file() {
    printf '%s' "${PASSGUARDIAN_MYSQL_PID_FILE:-$(iso_run_dir)/mysql.pid}"
}

iso_log_file() {
    printf '%s' "${PASSGUARDIAN_MYSQL_LOG_FILE:-$(iso_run_dir)/mysql.log}"
}

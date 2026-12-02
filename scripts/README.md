# Scripts — PASSGUARDIAN

## Descrição

A pasta `scripts/` reúne a automação executável do projeto. Os scripts de banco criam e preparam o MySQL 8 usado pela aplicação e pelos testes de integração; o SQL canônico continua versionado em [`database/`](../database/README.md).

> **Status:** scripts de banco implementados e validados. A pasta `development/` permanece reservada para automações de build e testes.

## Organização interna

| Diretório | Finalidade |
|---|---|
| [`database/`](database/README.md) | Criação da instância isolada, bancos, usuário DML, schema e parada da instância. |
| `development/` | Reservado para apoio ao build, testes e limpeza de artefatos. |
| `README.md` | Este guia. |

## Criação do banco em um comando

Pré-requisitos:

- MySQL 8.0+ com cliente `mysql` e servidor `mysqld` disponíveis;
- arquivo `.env` criado a partir de `.env.example`, com `PASSGUARDIAN_DB_USER` e `PASSGUARDIAN_DB_PASSWORD`;
- acesso administrativo ao MySQL **ou** uso da instância isolada.

### Opção A — MySQL do sistema

```bash
cp .env.example .env
# edite o .env com usuário e senha da aplicação

# Com root via socket/auth_socket:
./scripts/database/setup-database.sh

# Ou informe o administrador:
MYSQL_ADMIN_USER=root MYSQL_ADMIN_PASSWORD='senha-admin' \
  ./scripts/database/setup-database.sh
```

O script não executa `sudo`. Se o administrador exigir privilégios elevados, execute-o em uma sessão que já tenha esse acesso ou use a opção isolada.

### Opção B — instância isolada, sem sudo

```bash
./scripts/database/setup-database.sh --isolated
```

A instância é criada em `${TMPDIR:-/tmp}/passguardian-mysql-$UID/` (temporária e efêmera), escuta apenas em `127.0.0.1:3307` e usa root sem senha. Depois, ajuste o `.env` para a porta 3307. Para desligar:

```bash
./scripts/database/stop-isolated-mysql.sh
```

## Scripts disponíveis

| Script | Função |
|---|---|
| [`database/setup-database.sh`](database/setup-database.sh) | Executa o fluxo completo: bancos, usuário e schema. |
| [`database/00-start-isolated-mysql.sh`](database/00-start-isolated-mysql.sh) | Inicializa e inicia uma instância MySQL isolada em `/tmp`. |
| [`database/01-create-databases.sh`](database/01-create-databases.sh) | Cria `passguardian` e `passguardian_test` com `utf8mb4`. |
| [`database/02-create-app-user.sh`](database/02-create-app-user.sh) | Cria/atualiza o usuário da aplicação com apenas DML. |
| [`database/03-apply-schema.sh`](database/03-apply-schema.sh) | Aplica `database/DDL/initial-schema.sql` e valida as cinco tabelas. |
| [`database/stop-isolated-mysql.sh`](database/stop-isolated-mysql.sh) | Desliga a instância isolada sem apagar dados. |

## O que o fluxo cria

- banco `passguardian` (aplicação);
- banco `passguardian_test` (testes de integração);
- usuário `passguardian_app` em `localhost` e `127.0.0.1`;
- grants `SELECT`, `INSERT`, `UPDATE`, `DELETE` nos dois bancos;
- tabelas `usuarios`, `cofres`, `categorias`, `credenciais` e `chaves_usuario`.

O usuário da aplicação **não** recebe `CREATE`, `ALTER`, `DROP`, `INDEX` ou `REFERENCES`, e `root` nunca é usado pela aplicação.

## Segurança e idempotência

- Nenhum script executa `DROP DATABASE`, `DROP TABLE` ou `TRUNCATE`.
- `CREATE DATABASE/USER/TABLE IF NOT EXISTS` preserva estruturas existentes.
- Senhas não são impressas nem passadas na linha de comando; o acesso administrativo com senha usa arquivo temporário `0600`.
- `.env` e `.env.test` são lidos quando existem, mas variáveis já exportadas no ambiente têm precedência.
- A instância isolada é exclusivamente de desenvolvimento: root sem senha, escuta em localhost e usa diretório temporário em `/tmp`, sem credenciais versionadas.
- Para evoluir um banco já existente, use as migrações de [`database/migrations/`](../database/migrations/), não recrie o banco.

## Relação com o restante do projeto

- [`database/DDL/initial-schema.sql`](../database/DDL/initial-schema.sql) é o schema canônico usado por `03-apply-schema.sh`.
- [`database/migrations/`](../database/migrations/) contém a evolução incremental do esquema.
- [`docs/architecture/environment-setup.md`](../docs/architecture/environment-setup.md) descreve o ambiente completo.
- A aplicação lê `PASSGUARDIAN_DB_URL`, `PASSGUARDIAN_DB_USER` e `PASSGUARDIAN_DB_PASSWORD`; os testes usam as variáveis `PASSGUARDIAN_TEST_DB_*`.

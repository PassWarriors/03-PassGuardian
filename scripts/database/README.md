# Scripts de banco — PASSGUARDIAN

Esta pasta contém **todos os passos executáveis usados para criar o banco de dados** do PASSGUARDIAN em MySQL 8. A automação é idempotente e não remove bancos, tabelas ou dados.

O schema SQL canônico fica em [`database/DDL/initial-schema.sql`](../../database/DDL/initial-schema.sql); os scripts abaixo o aplicam e validam o resultado.

## Ordem do fluxo

```text
setup-database.sh
  ├── 00-start-isolated-mysql.sh   (somente com --isolated)
  ├── 01-create-databases.sh
  ├── 02-create-app-user.sh
  └── 03-apply-schema.sh
```

| Script | Responsabilidade |
|---|---|
| `setup-database.sh` | Orquestra a criação completa e valida o resultado. |
| `00-start-isolated-mysql.sh` | Inicializa/inicia uma instância MySQL própria em `/tmp`, sem sudo. |
| `01-create-databases.sh` | Cria os bancos da aplicação e de testes com `utf8mb4_unicode_ci`. |
| `02-create-app-user.sh` | Cria/atualiza o usuário DML e concede apenas `SELECT`, `INSERT`, `UPDATE`, `DELETE`. |
| `03-apply-schema.sh` | Aplica o DDL nos bancos e confere as cinco tabelas. |
| `stop-isolated-mysql.sh` | Desliga a instância isolada sem apagar o diretório de dados. |
| `common.sh` | Funções compartilhadas; não deve ser executado diretamente. |

## Uso rápido

### MySQL do sistema

```bash
cp .env.example .env
# edite PASSGUARDIAN_DB_USER e PASSGUARDIAN_DB_PASSWORD

./scripts/database/setup-database.sh
```

O acesso administrativo usa, por padrão, `root` via socket local. Para autenticação por TCP/senha:

```bash
MYSQL_ADMIN_USER=root \
MYSQL_ADMIN_PASSWORD='senha-do-admin' \
MYSQL_ADMIN_HOST=127.0.0.1 \
MYSQL_ADMIN_PORT=3306 \
./scripts/database/setup-database.sh
```

### Instância isolada

```bash
./scripts/database/setup-database.sh --isolated
```

- dados: `${TMPDIR:-/tmp}/passguardian-mysql-$UID/data`;
- socket: `${TMPDIR:-/tmp}/passguardian-mysql-$UID/run/mysql.sock`;
- porta: `3307`;
- root sem senha, acessível apenas em localhost;
- indicada somente para desenvolvimento/teste.

Depois de criar, ajuste o `.env` para `127.0.0.1:3307`. O próprio `setup-database.sh --isolated` imprime uma URL de exemplo. Para desligar:

```bash
./scripts/database/stop-isolated-mysql.sh
```

## Execução passo a passo

```bash
# 1. Bancos
./scripts/database/01-create-databases.sh

# 2. Usuário DML
./scripts/database/02-create-app-user.sh

# 3. Schema e validação
./scripts/database/03-apply-schema.sh
```

Para criar apenas o banco da aplicação, sem o banco de testes, acrescente `--without-test` aos três scripts ou ao orquestrador:

```bash
./scripts/database/setup-database.sh --without-test
```

## Variáveis

| Variável | Uso | Padrão |
|---|---|---|
| `PASSGUARDIAN_DB_NAME` | Nome do banco da aplicação. | nome da URL ou `passguardian` |
| `PASSGUARDIAN_TEST_DB_NAME` | Nome do banco de testes. | nome da URL ou `passguardian_test` |
| `PASSGUARDIAN_DB_USER` | Usuário DML da aplicação. | obrigatório |
| `PASSGUARDIAN_DB_PASSWORD` | Senha do usuário DML. | obrigatório |
| `PASSGUARDIAN_DB_HOSTS` | Hosts MySQL do usuário. | `localhost 127.0.0.1` |
| `MYSQL_ADMIN_USER` | Usuário administrativo. | `root` |
| `MYSQL_ADMIN_PASSWORD` | Senha administrativa. | sem senha |
| `MYSQL_ADMIN_SOCKET` | Socket administrativo. | conexão padrão |
| `MYSQL_ADMIN_HOST` | Host administrativo TCP. | `127.0.0.1` |
| `MYSQL_ADMIN_PORT` | Porta administrativa TCP. | `3306` |
| `PASSGUARDIAN_MYSQL_DATA_DIR` | Dados da instância isolada. | `${TMPDIR:-/tmp}/passguardian-mysql-$UID/data` |
| `PASSGUARDIAN_MYSQL_RUN_DIR` | Socket/log/pid da instância isolada. | `${TMPDIR:-/tmp}/passguardian-mysql-$UID/run` |
| `PASSGUARDIAN_MYSQL_PORT` | Porta da instância isolada. | `3307` |
| `PASSGUARDIAN_MYSQL_BASEDIR` | `--basedir` opcional do `mysqld`. | inferido |

As variáveis são lidas de `.env` e `.env.test` quando os arquivos existem. Variáveis já exportadas no ambiente têm precedência e não são sobrescritas.

## Segurança

- O usuário da aplicação recebe somente DML; DDL é executado pelo administrador.
- `root` é rejeitado como usuário da aplicação.
- Senhas não aparecem em `ps`, logs ou mensagens; o cliente administrativo com senha usa arquivo temporário `0600`.
- O banco de testes deve ter nome diferente do banco da aplicação, pois os testes limpam as tabelas.
- Não há `DROP DATABASE`, `DROP TABLE` ou `TRUNCATE` nos scripts.
- `.env` e `.env.test` são ignorados pelo Git; `.runtime/` permanece disponível para quem optar por um diretório persistente dentro do repositório.

## Solução de problemas

| Sintoma | Causa provável | Ação |
|---|---|---|
| `Access denied for user 'root'` | Sem acesso administrativo local. | Use `MYSQL_ADMIN_PASSWORD`, um socket adequado ou `--isolated`. |
| `Can't connect to local MySQL server` | MySQL parado ou URL/porta errada. | Inicie o serviço ou use `--isolated`. |
| `Port 3307 already in use` | Outra instância isolada ativa. | Use `stop-isolated-mysql.sh` ou defina `PASSGUARDIAN_MYSQL_PORT`. |
| `mysqld: command not found` | Servidor MySQL ausente. | Instale o MySQL 8 no ambiente; os scripts não instalam pacotes. |
| Tabelas antigas sem colunas novas | Banco criado por versão anterior. | Aplique as migrações de `database/migrations/`. |

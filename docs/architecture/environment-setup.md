# Ambiente de desenvolvimento — PASSGUARDIAN

Este documento descreve a preparação do ambiente.  
**Nenhum comando de instalação é executado automaticamente pelo projeto.**

---

## 1. Requisitos

| Ferramenta | Versão |
|---|---|
| JDK | 17 |
| Maven | 3.9+ |
| MySQL | 8.0+ |
| Git | qualquer versão recente |

O MySQL 8.0.46 está instalado e ativo neste ambiente. O JDK 17 e o Maven não estavam instalados no sistema; a validação do projeto foi feita com distribuições portáteis em `/tmp/opencode/tools`, sem `sudo` e sem alterar o sistema.

---

## 2. JDK 17 e Maven

### Opção A — instalação no sistema (Ubuntu/Linux Mint)

```bash
sudo apt update
sudo apt install -y openjdk-17-jdk maven
```

Validação:

```bash
java -version
javac -version
mvn -version
```

### Opção B — distribuições portáteis

```bash
mkdir -p /tmp/opencode/tools
cd /tmp/opencode/tools

curl -L --fail -o jdk17.tar.gz \
  'https://api.adoptium.net/v3/binary/latest/17/ga/linux/x64/jdk/hotspot/normal/eclipse'
tar -xzf jdk17.tar.gz
rm jdk17.tar.gz

curl -L --fail -o maven.tar.gz \
  'https://dlcdn.apache.org/maven/maven-3/3.9.16/binaries/apache-maven-3.9.16-bin.tar.gz'
tar -xzf maven.tar.gz
rm maven.tar.gz
```

Uso em cada shell:

```bash
export JAVA_HOME=/tmp/opencode/tools/jdk-17.0.21.1+2
export PATH="$JAVA_HOME/bin:/tmp/opencode/tools/apache-maven-3.9.16/bin:$PATH"
```

As versões exatas podem variar; ajuste os caminhos conforme os diretórios extraídos.

---

## 3. MySQL

### 3.1 Criação automatizada

Verificar o serviço e o cliente:

```bash
systemctl is-active mysql
mysql --version
```

O projeto possui um fluxo único que cria os bancos da aplicação e de testes, o usuário DML e aplica o schema:

```bash
cp .env.example .env
# edite PASSGUARDIAN_DB_USER e PASSGUARDIAN_DB_PASSWORD

./scripts/database/setup-database.sh
```

O acesso administrativo padrão é `root` via socket local. Se o administrador usar senha ou TCP:

```bash
MYSQL_ADMIN_USER=root \
MYSQL_ADMIN_PASSWORD='senha-admin' \
MYSQL_ADMIN_HOST=127.0.0.1 \
MYSQL_ADMIN_PORT=3306 \
./scripts/database/setup-database.sh
```

Quando o socket exigir privilégios elevados, execute o script em uma sessão já autorizada (por exemplo, `sudo ./scripts/database/setup-database.sh`). O script em si não chama `sudo` e não instala pacotes.

O fluxo é idempotente e não executa `DROP DATABASE`, `DROP TABLE` ou `TRUNCATE`. Ele cria:

- `passguardian` e `passguardian_test` com `utf8mb4_unicode_ci`;
- usuário `passguardian_app` em `localhost` e `127.0.0.1`;
- grants `SELECT`, `INSERT`, `UPDATE` e `DELETE` nos dois bancos;
- as cinco tabelas do schema canônico.

Verificação:

```bash
mysql -u root -p -e "SHOW DATABASES LIKE 'passguardian%';"
```

### 3.2 Banco de testes

Os testes de integração usam `passguardian_test` e só rodam quando `PASSGUARDIAN_TEST_DB_URL` está definida. O `setup-database.sh` já cria esse banco, concede DML ao mesmo usuário e aplica o schema.

Nunca aponte os testes para o banco de desenvolvimento real: o teste limpa as tabelas antes e depois de cada caso. O script recusa nomes de banco iguais para aplicação e testes.

### 3.3 Instância isolada (alternativa sem `sudo`)

Quando não há acesso administrativo ao MySQL do sistema, use:

```bash
./scripts/database/setup-database.sh --isolated
```

A instância é inicializada em `${TMPDIR:-/tmp}/passguardian-mysql-$UID/` (temporária e efêmera), escuta apenas em `127.0.0.1:3307` e usa root sem senha. Ela é exclusiva para desenvolvimento e testes locais; não substitui a instalação administrada. Ajuste o `.env` para a porta 3307.

Para desligar sem apagar os dados:

```bash
./scripts/database/stop-isolated-mysql.sh
```

Detalhes, variáveis e solução de problemas: [`scripts/database/README.md`](../scripts/database/README.md).

### 3.4 Artefatos SQL

- [`database/DDL/initial-schema.sql`](../../database/DDL/initial-schema.sql): schema canônico aplicado pelo script.
- [`database/migrations/`](../../database/migrations/): evolução incremental para bancos existentes.
- [`database/DDL/create-app-user.sql.example`](../../database/DDL/create-app-user.sql.example): alternativa manual para criação do usuário, sem senha real.


---

## 4. Variáveis de ambiente

Copie o modelo:

```bash
cp .env.example .env
```

Edite `.env` com a URL, o usuário e a senha locais.

Para carregar no shell atual:

```bash
set -a
source .env
set +a
```

Variáveis esperadas:

```text
PASSGUARDIAN_DB_URL
PASSGUARDIAN_DB_USER
PASSGUARDIAN_DB_PASSWORD
```

Para os testes de integração, copie `.env.test.example` para `.env.test` e preencha:

```text
PASSGUARDIAN_TEST_DB_URL
PASSGUARDIAN_TEST_DB_USER
PASSGUARDIAN_TEST_DB_PASSWORD
```

A URL de exemplo usa `useSSL=false` e `allowPublicKeyRetrieval=true`, adequada apenas para desenvolvimento local. Em produção, habilite TLS.

---

## 5. Build e testes

```bash
mvn clean compile
mvn test
mvn package
```

Para incluir os testes de integração:

```bash
set -a
source .env.test
set +a
mvn test
```

Sem `PASSGUARDIAN_TEST_DB_URL`, a classe de integração é ignorada e os testes unitários continuam executando.

---

## 6. Execução

Com as variáveis carregadas:

```bash
mvn exec:java
```

Ou, após o empacotamento, pela classe principal:

```bash
java -cp target/passguardian-0.2.0.jar \
  br.com.passwarriors.passguardian.PassGuardianApplication
```

A interface aceita `--no-color`, `--ascii`, `--width=N` e `--help`:

```bash
mvn exec:java -Dexec.args="--no-color"
mvn exec:java -Dexec.args="--ascii --width=90"
```

Quando a saída não é um terminal interativo, as cores são desativadas automaticamente. As variáveis `NO_COLOR`, `PASSGUARDIAN_NO_COLOR` e `PASSGUARDIAN_ASCII` também controlam a apresentação.

O `pom.xml` não gera um JAR executável com dependências embutidas; para executar fora do Maven, inclua o classpath das dependências ou use `mvn exec:java`.

A aplicação valida a conexão com o banco antes de abrir a tela de autenticação. Se a conexão falhar, uma mensagem orienta a conferir as variáveis de ambiente e o MySQL.

---

## 7. Segurança do ambiente

- Não use o usuário `root` do MySQL na aplicação.
- Não versione `.env`, `.env.test` nem `database/DDL/create-app-user.sql`.
- Não registre senhas, hashes completos ou chaves em logs.
- Não execute scripts destrutivos no banco.
- Mantenha o MySQL acessível apenas em `127.0.0.1` no ambiente local.
- A DEK existe apenas em memória durante a sessão; encerrar a sessão invalida o acesso.

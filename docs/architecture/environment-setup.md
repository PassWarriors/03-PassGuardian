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

### 3.1 Banco da aplicação

Verificar o serviço:

```bash
systemctl is-active mysql
mysql --version
```

Criar o banco e as tabelas como administrador:

```bash
sudo mysql < database/DDL/initial-schema.sql
```

Criar o usuário da aplicação:

```bash
cp database/DDL/create-app-user.sql.example database/DDL/create-app-user.sql
```

Edite `database/DDL/create-app-user.sql` e substitua:

- `{{APP_USER}}` pelo nome do usuário, por exemplo `passguardian_app`;
- `{{APP_PASSWORD}}` por uma senha forte.

Depois:

```bash
sudo mysql < database/DDL/create-app-user.sql
```

O arquivo preenchido é ignorado pelo Git. Não o versione.

Verificar:

```bash
sudo mysql -e "SHOW DATABASES LIKE 'passguardian';"
sudo mysql -e "SELECT user, host FROM mysql.user WHERE user = 'passguardian_app';"
```

### 3.2 Banco de testes

Os testes de integração usam um banco separado e só rodam quando `PASSGUARDIAN_TEST_DB_URL` está definida. Crie `passguardian_test` com o mesmo esquema e conceda DML ao usuário da aplicação. Como `initial-schema.sql` contém `USE passguardian`, troque o nome do banco ao aplicar no banco de testes:

```bash
sudo mysql -e "CREATE DATABASE passguardian_test CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
sudo mysql -e "GRANT SELECT, INSERT, UPDATE, DELETE ON passguardian_test.* TO 'passguardian_app'@'localhost';"
sed 's/`passguardian`/`passguardian_test`/g' database/DDL/initial-schema.sql | sudo mysql
```

Nunca aponte os testes para o banco de produção/desenvolvimento real: o teste limpa as tabelas antes e depois de cada caso.

### 3.3 Instância isolada (alternativa sem `sudo`)

Quando não há acesso administrativo ao MySQL do sistema, é possível inicializar uma instância isolada em `/tmp` para desenvolvimento e testes:

```bash
mkdir -p /tmp/opencode/mysql-data /tmp/opencode/mysql-run
mysqld --no-defaults --initialize-insecure \
  --datadir=/tmp/opencode/mysql-data --basedir=/usr

mysqld --no-defaults \
  --datadir=/tmp/opencode/mysql-data \
  --socket=/tmp/opencode/mysql-run/mysql.sock \
  --port=3307 --bind-address=127.0.0.1 \
  --pid-file=/tmp/opencode/mysql-run/mysql.pid \
  --log-error=/tmp/opencode/mysql-run/mysql.log \
  --mysqlx=0 &
```

Depois, crie os bancos, o usuário DML e aplique o schema usando o socket ou a porta 3307. Essa instância é efêmera e não substitui a instalação administrada.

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
java -cp target/passguardian-0.1.0-SNAPSHOT.jar \
  br.com.passwarriors.passguardian.PassGuardianApplication
```

O `pom.xml` não gera um JAR executável com dependências embutidas; para executar fora do Maven, inclua o classpath das dependências ou use `mvn exec:java`.

A aplicação valida a conexão com o banco antes de abrir a tela de login. Se a conexão falhar, uma mensagem orienta a conferir as variáveis de ambiente e o MySQL.

---

## 7. Segurança do ambiente

- Não use o usuário `root` do MySQL na aplicação.
- Não versione `.env`, `.env.test` nem `database/DDL/create-app-user.sql`.
- Não registre senhas, hashes completos ou chaves em logs.
- Não execute scripts destrutivos no banco.
- Mantenha o MySQL acessível apenas em `127.0.0.1` no ambiente local.
- A DEK existe apenas em memória durante a sessão; encerrar a sessão invalida o acesso.

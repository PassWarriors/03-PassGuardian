# Arquitetura — PASSGUARDIAN

**Status:** arquitetura implementada com build e testes validados.  
**Branch de desenvolvimento:** `Branch-para-Desenvolvimento`.  
**Versão-alvo:** Java 17 + Maven + MySQL 8 + JDBC.

---

## 1. Decisões técnicas

| Item | Decisão |
|---|---|
| Linguagem | Java |
| Versão-alvo | JDK 17 |
| Build | Maven |
| Banco | MySQL 8 |
| Persistência | JDBC, `PreparedStatement`, `ResultSet`, try-with-resources |
| Arquitetura | MVC + DAO + Service |
| Interface | Terminal Linux, com cores ANSI de 24 bits e fallback ASCII |
| Pacote-base | `br.com.passwarriors.passguardian` |
| Criptografia de credenciais | AES-GCM |
| Hash de autenticação | Argon2id (BouncyCastle), implementado |
| Testes | JUnit 5 |
| Integração externa | Have I Been Pwned, por k-Anonymity |

Não serão introduzidos Spring, Hibernate ou JPA.

---

## 2. Camadas e direção de dependências

```text
ui
 ↓
controller
 ↓
service
 ├── security
 ├── integration/hibp
 └── dao
      ↓
   database
      ↓
    MySQL
```

O pacote `model` é compartilhado. `util` e `config` não dependem das camadas de domínio.

| Pacote | Responsabilidade | Não deve fazer |
|---|---|---|
| `model` | Entidades, invariantes e relacionamentos | SQL, JDBC, criptografia, UI |
| `dao` | CRUD, consultas, mapeamento `ResultSet` ↔ Model | Regras de negócio, criptografia, UI |
| `service` | Casos de uso, validações, transações, orquestração | SQL direto, lógica de apresentação |
| `controller` | Coordenar UI e Services, traduzir resultados | SQL, criptografia, regras de negócio |
| `ui` | Menus, entrada, formatação e navegação no terminal | SQL, regras de negócio, criptografia |
| `database` | Obtenção de conexões JDBC e configuração | SQL de domínio, transações de negócio |
| `security/crypto` | Criptografia e descriptografia AES-GCM | Persistência, UI |
| `security/hashing` | Hash e verificação de senhas de autenticação | Persistência, UI |
| `security/password` | Análise heurística e geração com `SecureRandom` | Persistência, UI, acesso a chaves |
| `integration/hibp` | HTTP, k-Anonymity e tratamento da resposta | UI, persistência |
| `config` | Carregamento de configurações | Credenciais versionadas |
| `util` | Utilitários independentes | Regras de domínio |

---

## 3. Injeção de dependências

A injeção será manual, por construtor, sem framework:

```text
PassGuardianApplication
 ├── lê configurações
 ├── cria DatabaseConnection
 ├── cria DAOs
 ├── cria Services
 ├── cria Controllers
 └── inicia a interface de terminal
```

Cada classe recebe suas dependências pelo construtor. Não serão usados singletons globais nem conexões estáticas compartilhadas.

---

## 4. Persistência e transações

- `DatabaseConnection` lê `PASSGUARDIAN_DB_URL`, `PASSGUARDIAN_DB_USER` e `PASSGUARDIAN_DB_PASSWORD` do ambiente.
- Cada operação simples abre uma conexão, executa e fecha com try-with-resources.
- Para operações que envolvem mais de um DAO, o Service abre uma conexão, desativa o autocommit, passa a mesma conexão aos DAOs e confirma ou reverte a transação.
- Os DAOs não gerenciam transações; apenas participam da conexão recebida.
- O DAO não executa criptografia: persiste e recupera `senha_cifrada` e `nonce` já protegidos.

---

## 5. Propriedade dos dados

Toda operação de cofre, categoria e credencial deve considerar o usuário autenticado.

- Consultas, atualizações e exclusões incluem o `usuario_id` na cláusula `WHERE`.
- O banco reforça a propriedade com FKs compostas:
  - `(cofre_id, usuario_id)` → `cofres(id, usuario_id)`
  - `(categoria_id, usuario_id)` → `categorias(id, usuario_id)`
- A coluna `credenciais.usuario_id` é de integridade, não um atributo do Model.
- Um usuário não pode acessar dados de outro apenas conhecendo o ID.

---

## 6. Segurança

### Autenticação

- A senha de autenticação nunca é armazenada em claro.
- O hash é gerado por `security/hashing`.
- Argon2id é o alvo; se a dependência não puder ser validada no ambiente, PBKDF2-HMAC-SHA256 será usado e documentado.
- Salt individual por usuário.
- `usuarios.senha_hash` não é chave de criptografia.

### Credenciais

- AES-GCM com nonce de 12 bytes, tag de 128 bits e chave de 256 bits.
- `senha_cifrada` armazena texto cifrado + tag.
- `nonce` é armazenado separadamente.
- Hierarquia KEK/DEK implementada: a senha mestra deriva uma KEK com Argon2id; a KEK encapsula a DEK; a DEK cifra as credenciais.
- O material de chave fica em `chaves_usuario` (`kdf_salt`, parâmetros, `dek_cifrada`, `dek_nonce`, `versao`).
- A DEK existe apenas em memória durante a sessão; a troca de senha mestra reencapsula a DEK sem recifrar credenciais.
- Detalhes em `docs/security/security-architecture.md`.

### HIBP

- SHA-1 é usado apenas para o protocolo HIBP.
- Apenas o prefixo de 5 caracteres do hash é enviado.
- A comparação do sufixo é local.
- Senhas e hashes completos nunca são registrados em logs.
- A chamada HTTP terá timeout e tratamento de falhas.

---

## 7. Configuração

Variáveis de ambiente:

```text
PASSGUARDIAN_DB_URL
PASSGUARDIAN_DB_USER
PASSGUARDIAN_DB_PASSWORD
```

O arquivo `.env.example` documenta o formato. O `.env` real é ignorado pelo Git.

O usuário MySQL da aplicação não é `root` e recebe apenas `SELECT`, `INSERT`, `UPDATE` e `DELETE` nos bancos `passguardian` e `passguardian_test`.

---

## 8. Banco de dados

- Banco da aplicação: `passguardian`.
- Banco de testes: `passguardian_test`.
- Engine: InnoDB.
- Charset: `utf8mb4`.
- Script de criação: `database/DDL/initial-schema.sql`.
- Automação de criação: `scripts/database/setup-database.sh`.
- Migração inicial: `database/migrations/V001__initial_schema.sql`.
- Migração do material de chave: `database/migrations/V002__chaves_usuario.sql`.
- DER e dicionário: `database/DER/passguardian-der.md`.
- Usuário da aplicação: criado por `scripts/database/02-create-app-user.sh`, com apenas DML.

Ordem de preparação:

1. Configurar as variáveis de ambiente no `.env`.
2. Executar `scripts/database/setup-database.sh` (ou `--isolated` sem acesso administrativo).
3. Validar a conexão pela aplicação.

O script cria os dois bancos, o usuário DML e aplica o schema; é idempotente e não remove dados. Nenhum comando é executado automaticamente sem autorização.

---

## 9. Build e execução

O projeto usa Maven e Java 17. O `pom.xml` está configurado com:

- `maven.compiler.release` 17;
- `mysql-connector-j` 8.4.0 em escopo `runtime`;
- `bcprov-jdk18on` 1.87 para Argon2id;
- JUnit 5.14.5 para testes;
- `exec-maven-plugin` apontando para `br.com.passwarriors.passguardian.PassGuardianApplication`.

Comandos:

```bash
mvn clean compile
mvn test
mvn package
mvn exec:java
```

A aplicação exige as variáveis `PASSGUARDIAN_DB_URL`, `PASSGUARDIAN_DB_USER` e `PASSGUARDIAN_DB_PASSWORD`. Os testes de integração são habilitados por `PASSGUARDIAN_TEST_DB_URL` e usam um banco separado. O procedimento de instalação está em `docs/architecture/environment-setup.md`.

### Interface de terminal

- `Terminal`: cores ANSI de 24 bits, molduras Unicode/ASCII, títulos e mensagens.
- `EntradaConsole`: leitura de linhas e de senhas com `Console.readPassword()` quando disponível.
- `ConsoleView`: dashboard, listagens, detalhes, análise e resultados HIBP.
- `PassGuardianConsole` e menus: autenticação, dashboard, credenciais, cofres, categorias, conta e ferramentas.
- `security/password`: `AnalisadorSenha` e `GeradorSenha`, sem acesso a banco ou chaves.

---

## 10. Pendências arquiteturais

1. Definição do fluxo de recuperação de acesso.
2. Empacotamento/instalação para distribuição.

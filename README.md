# PassGuardian V 0.2.0

**PASSGUARDIAN** é um gerenciador de senhas para terminal Linux desenvolvido em Java 17 pela startup fictícia **PASSWARRIORS**, como projeto da disciplina de Programação Orientada a Objetos.

> **Status:** implementação funcional concluída para o escopo acadêmico. Build e 99 testes automatizados (6 de integração) validados com JDK 17 e Maven. O sistema não deve ser apresentado como pronto para produção.

## Versão

**Versão atual:** 0.2.0 — 2026-12-01

| Versão | Data | Tipo | Mudança |
|---|---|---|---|
| 0.2.0 | 2026-12-01 | Minor | Interface exclusivamente de terminal com dashboard, cofre pesquisável, CRUD de credenciais, revelação de senhas, análise de força, gerador com `SecureRandom`, HIBP, cofres e categorias. |
| 0.1.0 | 2026-12-01 | Inicial | Implementação do escopo acadêmico: autenticação Argon2id, cofres, categorias, credenciais com AES-256-GCM, hierarquia KEK/DEK, HIBP, interface Swing, testes e automação do MySQL. |

Critérios de incremento, sempre sincronizados entre este README e o `pom.xml`:

- **X (major):** mudanças grandes ou incompatíveis, como alteração de arquitetura, esquema incompatível ou novo escopo de domínio.
- **Y (minor):** novas funcionalidades compatíveis, como novos casos de uso, telas, serviços, scripts ou integrações.
- **Z (patch):** correções de bugs, ajustes pequenos, correções de documentação e atualizações pontuais de dependências.

As versões são registradas sem o sufixo `-SNAPSHOT`.

## Objetivo

Centralizar o armazenamento e a organização de credenciais, protegendo os dados com autenticação forte, criptografia das senhas e verificação de vazamentos sem expor os segredos.

## Funcionalidades implementadas

- Interface exclusivamente textual para terminal Linux, sem Swing ou JavaFX.
- Dashboard com total de senhas, contagem por categoria e os quatro registros mais recentes.
- Cofre com busca textual por serviço, domínio, e-mail ou usuário.
- Filtros simultâneos por categoria e por cofre, com paginação da listagem.
- Criação, leitura, edição e exclusão de credenciais.
- Revelação de senha sob demanda, com retorno à visualização mascarada.
- Análise heurística de força de 0 a 100, com classificação, problemas e recomendações; os campos `forca`/`nivel_forca` são preenchidos no cadastro e na troca de senha.
- Gerador de senhas com `SecureRandom`, grupos selecionáveis, garantia de um caractere por grupo e embaralhamento seguro.
- Verificação de vazamento via Have I Been Pwned com k-Anonymity (apenas o prefixo SHA-1 de 5 caracteres é enviado).
- Cadastro e autenticação de usuários com Argon2id.
- Criação, listagem, renomeação e exclusão de cofres.
- Criação, listagem, renomeação e exclusão de categorias por usuário.
- Criptografia das senhas das credenciais com AES-256-GCM.
- Hierarquia de chaves KEK/DEK: a senha mestra protege a chave de dados, e a troca de senha mestra não exige recifrar todas as credenciais.
- Isolamento dos dados por usuário no Service e no banco, com FKs compostas.
- Cores ANSI de 24 bits da paleta PASSWARRIORS, com opção sem cor e molduras ASCII quando necessário.
- Entrada de senhas mascarada com `Console.readPassword()` quando o terminal oferece suporte.

## Tecnologias

| Item | Versão/uso |
|---|---|
| Java | 17 |
| Build | Maven |
| Banco | MySQL 8 |
| Persistência | JDBC puro, `PreparedStatement`, transações |
| Arquitetura | MVC + DAO + Service, injeção por construtor |
| Hash | Argon2id (BouncyCastle) |
| Criptografia | AES-256-GCM |
| Aleatoriedade | `SecureRandom` |
| Testes | JUnit 5 |
| UI | Terminal (ANSI de 24 bits e fallback ASCII) |

Sem Spring, Hibernate ou JPA.

## Requisitos

- JDK 17
- Maven 3.9+
- MySQL 8.0+
- Terminal Linux com suporte a UTF-8 para a apresentação completa

## Preparação do banco

A criação do banco está automatizada em [`scripts/database/`](scripts/database/README.md). O fluxo cria `passguardian`, `passguardian_test`, o usuário DML da aplicação e aplica o schema canônico. Nada é removido.

Antes, crie e preencha o `.env` conforme a seção **Configuração**.

Com o MySQL do sistema e acesso administrativo:

```bash
./scripts/database/setup-database.sh
```

Se o administrador exigir senha ou conexão TCP:

```bash
MYSQL_ADMIN_USER=root \
MYSQL_ADMIN_PASSWORD='senha-admin' \
MYSQL_ADMIN_HOST=127.0.0.1 \
MYSQL_ADMIN_PORT=3306 \
./scripts/database/setup-database.sh
```

Sem acesso administrativo ao MySQL do sistema, use uma instância isolada de desenvolvimento:

```bash
./scripts/database/setup-database.sh --isolated
```

Ela escuta em `127.0.0.1:3307` e guarda os dados em `${TMPDIR:-/tmp}/passguardian-mysql-$UID/` (temporário e efêmero). Ajuste o `.env` para essa porta. Para desligar:

```bash
./scripts/database/stop-isolated-mysql.sh
```

O usuário da aplicação recebe apenas `SELECT`, `INSERT`, `UPDATE` e `DELETE`; `root` nunca é usado pela aplicação. Para executar cada etapa separadamente, consulte [`scripts/database/README.md`](scripts/database/README.md).

## Configuração

Copie o modelo e preencha com os dados locais:

```bash
cp .env.example .env
```

Variáveis:

```text
PASSGUARDIAN_DB_URL
PASSGUARDIAN_DB_USER
PASSGUARDIAN_DB_PASSWORD
```

Carregue no shell antes de executar:

```bash
set -a
source .env
set +a
```

O arquivo `.env` é ignorado pelo Git.

## Build, testes e execução

```bash
mvn clean compile
mvn test
mvn package
mvn exec:java
```

Para habilitar os testes de integração, copie `.env.test.example` para `.env.test` (arquivo ignorado pelo Git) e preencha com o banco de testes. Depois carregue-o antes de `mvn test`. Sem essas variáveis, os testes de integração são ignorados e os testes unitários continuam executando.

O JAR é gerado em `target/passguardian-0.2.0.jar`.

### Opções da interface

```bash
mvn exec:java -Dexec.args="--no-color"
mvn exec:java -Dexec.args="--ascii"
mvn exec:java -Dexec.args="--width=90"
mvn exec:java -Dexec.args="--help"
```

`NO_COLOR` e `PASSGUARDIAN_NO_COLOR` também desativam as cores. `PASSGUARDIAN_ASCII` força as molduras ASCII. Quando a saída não é um terminal interativo, as cores são desativadas automaticamente.

## Estrutura

```text
src/main/java/br/com/passwarriors/passguardian/
├── PassGuardianApplication.java
├── config/          # leitura de variáveis de ambiente
├── controller/      # controladores MVC
├── dao/             # JDBC, PreparedStatement e mapeamento
├── database/        # conexão e transações
├── integration/hibp # cliente HIBP
├── model/           # Usuario, Cofre, Categoria, Credencial
├── security/        # Argon2id, AES-GCM, KEK/DEK e ferramentas de senha
├── service/         # regras de negócio, sessão e validações
├── ui/console/      # terminal, entrada, menus e apresentação
└── util/            # filtro de credenciais sem acesso a dados

database/            # DDL, migrações e DER
docs/                # arquitetura, requisitos, segurança e UML
src/test/            # testes unitários e de integração
```

## Segurança

- `usuarios.senha_hash` é exclusivo para autenticação e nunca é usado como chave AES.
- O material de chave fica em `chaves_usuario`: salt e parâmetros do Argon2id, DEK encapsulada e nonce.
- A senha mestra, a KEK e a DEK em claro nunca são persistidas.
- A DEK existe apenas em memória durante a sessão autenticada e é invalidada ao sair.
- Credenciais usam AES-GCM com nonce de 12 bytes e tag de 128 bits.
- A interface não acessa o banco, não executa criptografia e não recebe a DEK.
- Senhas em claro não são registradas em logs nem mantidas em estruturas permanentes da UI.
- Nenhuma senha, chave ou token é versionado.
- A consulta HIBP envia apenas o prefixo de 5 caracteres do SHA-1.

Detalhes em [`docs/security/security-architecture.md`](docs/security/security-architecture.md).

## Escopo não implementado

- Recuperação de acesso.
- Cópia de senhas para a área de transferência.
- Compartilhamento de cofres, sincronização em nuvem e aplicativo mobile.
- Empacotamento/instalação para distribuição.

## Documentação

- [Arquitetura](docs/architecture/architecture.md)
- [Ambiente de desenvolvimento](docs/architecture/environment-setup.md)
- [Requisitos](docs/requirements/requirements.md)
- [Segurança](docs/security/security-architecture.md)
- [DER](database/DER/passguardian-der.md)
- [Diagrama de classes](docs/uml/class-diagram.md)
- [Modelo entidade-relacionamento](docs/uml/entity-relationship.md)

## Observação acadêmica

O projeto tem finalidade educacional. Antes de qualquer uso real, ainda seriam necessários endurecimento contra ameaças locais, tratamento de recuperação de acesso, revisão independente de segurança e estratégia de distribuição/atualização.

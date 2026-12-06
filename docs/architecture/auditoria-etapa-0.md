# Auditoria arquitetural — Etapa 0

**Projeto:** PASSGUARDIAN  
**Branch:** `Branch-para-Desenvolvimento`  
**Status:** auditoria concluída; nenhuma implementação de código realizada.

> **Nota histórica:** este documento registra a Etapa 0, anterior à implementação. As referências a Swing descrevem o estado da época; a versão atual usa exclusivamente a interface de terminal em `ui/console/`.

## 1. Objetivo e método

Esta auditoria verificou a estrutura do repositório, a documentação existente, os artefatos de banco, a configuração de Java/build e o código disponível nas branches. O objetivo é orientar a implementação futura sem antecipar decisões ou criar funcionalidades fictícias.

Foram examinados:

- a branch `main`;
- a branch remota `origin/HaveIBeenPwnedAPI`;
- os READMEs de `docs/`, `src/`, `database/`, `scripts/`, `resources/` e `support/`;
- os diretórios de UML, DER, DDL, DML e migrations;
- o projeto de referência [Agenda de Contatos](https://github.com/rogermsarmento/agenda-contatos).

## 2. Diagnóstico da estrutura atual

### 2.1 Branch `main`

A `main` contém apenas a estrutura de diretórios, READMEs, `.gitkeep`, `LICENSE` e `.gitignore`. Não possui:

- classes Java;
- `pom.xml` ou outro build;
- scripts SQL;
- DER;
- diagramas UML;
- documentos de requisitos, arquitetura ou segurança;
- banco de dados implementado.

### 2.2 Protótipo na branch `origin/HaveIBeenPwnedAPI`

Existe um protótipo Java na branch remota `origin/HaveIBeenPwnedAPI` (commit `32c81eb`, versão v0.3.1), com:

```text
pom.xml
src/main/java/br/edu/
├── principal/Principal.java
├── API/PwnedPasswords.java
├── Hash/HashUtil.java
├── Swing/TelaGuardian.java
├── Swing/TelaGuardian.form
└── uiux/TelaPrincipal.java
```

Características:

- Java 17 e Maven;
- interface Swing;
- `java.net.http.HttpClient`;
- SHA-1 para o protocolo HIBP;
- nenhuma dependência externa declarada;
- nenhum Model, DAO, Service ou Controller;
- nenhum banco de dados;
- arquivos `target/` versionados;
- pacotes `br.edu.*`, diferentes do pacote planejado.

O protótipo implementa apenas a verificação de senhas vazadas, não o gerenciador de senhas completo. Ele deve ser preservado, mas não mesclado diretamente na estrutura atual.

### 2.3 Documentação

Os READMEs descrevem a arquitetura planejada em camadas:

- `model`, `dao`, `service`, `controller`, `ui`;
- `security/crypto` e `security/hashing`;
- `integration/hibp`;
- `database` e `config`;
- testes por camada.

Porém, os diretórios de arquitetura, requisitos, segurança, UML, DER, DDL, DML e migrations estão vazios, apenas com `.gitkeep`.

### 2.4 Java, build e banco

O ambiente original não possuía Java, Maven, Gradle ou MySQL. O MySQL 8.0 foi instalado posteriormente, mas o projeto ainda não possui build configurado.

O protótipo tem um `pom.xml` com:

```text
groupId:    com.mycompany
artifactId: HaveIBeenPwned
Java:       17
```

A estrutura da `main` segue o layout Maven, mas não há `pom.xml`.

## 3. Comparação com o Agenda de Contatos

| Aspecto | Agenda de Contatos | PASSGUARDIAN `main` | Protótipo HIBP |
|---|---|---|---|
| Build | Eclipse, sem Maven | Nenhum build | Maven, Java 17 |
| Java | Java 21 | Não configurado | Java 17 |
| Pacotes | `br.edu.principal`, `modelo`, `visao`, `controle`, `dao`, `conexao` | `br.com.passwarriors.passguardian.*` | `br.edu.*` |
| MVC | Completo, em terminal | Planejado | Não aplicado |
| DAO | `ContatoDAO` | Planejado | Nenhum |
| Service | Não existe | Planejado | Nenhum |
| Banco | MySQL + JDBC | MySQL ou SQLite, indefinido | Nenhum |
| Segurança | Credenciais fixas no código | Planejada | SHA-1 apenas para HIBP |
| Injeção de dependência | Manual no `Principal` | Planejada | Instanciação direta na tela |
| Interface | Terminal; Swing planejado | Desktop, toolkit indefinido | Swing |
| Testes | Funcionais manuais | Planejados | Nenhum |

### O que aproveitar do Agenda de Contatos

- separação entre Model, View, Controller e DAO;
- DAO concentrando SQL e mapeamento de `ResultSet`;
- injeção de dependência por construtor;
- composição das dependências no ponto de entrada;
- uso de `PreparedStatement` e `try-with-resources`.

### O que não copiar

- credenciais e senha do banco fixas em `Conexao`;
- Controller como simples repasse ao DAO;
- View tratando `SQLException` e controlando fluxo de negócio;
- criação de banco/tabela hardcoded na aplicação;
- DAO abrindo conexão própria sem suporte a transações;
- ausência de camada de serviço para regras de segurança.

## 4. Arquitetura recomendada

### 4.1 Visão geral

Manter o padrão **MVC + DAO + Service + injeção de dependências**:

```text
UI / View
   ↓
Controller
   ↓
Service
   ├── Security (hashing/crypto)
   ├── Integration HIBP
   └── DAO
          ↓
      Database
          ↓
      MySQL/SQLite
```

### 4.2 Responsabilidades por camada

| Camada | Responsabilidade | Não deve fazer |
|---|---|---|
| `model` | Entidades, objetos de valor, invariantes | SQL, acesso a banco, UI |
| `dao` | SQL, CRUD, mapeamento de registros | Regras de negócio, criptografia, UI |
| `service` | Casos de uso, transações, autenticação, orquestração | SQL direto, Swing |
| `controller` | Coordenar UI e serviços, validar entrada, apresentar resultados | SQL, criptografia |
| `ui` | Telas, componentes, eventos | SQL, regras de negócio |
| `database` | Conexões, transações, configuração de persistência | Regras de domínio |
| `security` | Hash, cifra, derivação de chave, aleatoriedade segura | Persistência |
| `integration/hibp` | HTTP, k-Anonymity, tratamento da resposta | UI, persistência |
| `config` | Carregar configurações da aplicação | Credenciais versionadas |
| `util` | Utilitários genéricos e independentes | Regras de domínio |

### 4.3 Injeção de dependências

Adotar injeção por construtor, com um ponto de composição explícito:

```text
Aplicação/Main
 ├── cria ConnectionFactory
 ├── cria DAOs
 ├── cria Services
 ├── cria Controllers
 └── cria e inicia a View
```

A estrutura atual não possui um pacote explícito para o ponto de entrada. Essa decisão deve ser formalizada antes da implementação.

### 4.4 DAOs e transações

- Preferir interfaces de DAO com implementações JDBC, ou classes concretas com injeção por construtor, conforme o nível de simplicidade adotado.
- O DAO deve receber uma conexão ou uma fábrica de conexões; não deve abrir conexões independentes quando a operação precisar participar de uma transação.
- A fronteira transacional deve ficar no Service.
- O DAO não deve criptografar dados: recebe e devolve dados já cifrados pelo Service/Security.

### 4.5 Segurança

Componentes necessários:

- hash e verificação da senha mestra;
- derivação de chave a partir da senha mestra;
- criptografia autenticada das credenciais;
- geração segura de salts, IVs/nonces e chaves;
- armazenamento de chaves e recuperação de acesso;
- comparações em tempo constante quando aplicável;
- validação de entrada e uso de `PreparedStatement`;
- não registrar senhas, hashes completos ou dados sensíveis;
- HIBP sempre por k-Anonymity, sem enviar a senha ou o hash completo;
- configurações e credenciais fora do Git.

### 4.6 HIBP

A integração deve ficar isolada em `integration/hibp` e ser chamada por um Service. A UI não deve conhecer HTTP nem SHA-1. O protótipo atual tem a lógica básica de k-Anonymity, mas precisa de:

- timeout;
- verificação de status HTTP;
- tratamento de resposta vazia ou malformada;
- tratamento de falha de rede;
- ausência de logs sensíveis;
- execução fora da thread da interface;
- testes com resposta simulada.

## 5. Entidades identificadas

Não há DER, UML ou requisitos que definam atributos. As entidades diretamente identificáveis na documentação são:

| Entidade | Evidência documental | Atributos definidos | Situação |
|---|---|---|---|
| `Usuario` | Cadastro, autenticação e gerenciamento de usuários | Nenhum | Identificada, não formalizada |
| `Credencial` | Armazenamento e organização de credenciais | Nenhum | Identificada, não formalizada |

Não foram identificadas, na documentação atual, entidades como `Categoria`, `Tag`, `Cofre`, `Histórico de verificação` ou `Compartilhamento`. Essas entidades não devem ser criadas sem requisito e modelagem formais.

### 5.1 Relacionamentos

Nenhum relacionamento está formalizado, pois não há DER nem diagrama de classes.

Hipótese mínima para validação:

```text
Usuario 1 ─── N Credencial
```

Essa relação só faz sentido se o sistema for multiusuário. A documentação não afirma isso explicitamente. Se o PASSGUARDIAN for local e monousuário, `Usuario` pode ser apenas um registro de autenticação, sem relacionamento com credenciais.

Também não está definido se credenciais terão categorias, favoritos, etiquetas ou agrupamentos.

### 5.2 Tabelas, atributos e restrições

Não há nenhuma tabela, coluna ou restrição definida.

- `database/DER/` contém apenas `.gitkeep`;
- `database/DDL/`, `DML/` e `migrations/` estão vazios;
- o protótipo HIBP não usa banco;
- a tabela `tbContato` do Agenda de Contatos pertence ao projeto de referência e não deve ser copiada.

Não é possível definir o schema sem formalizar requisitos, entidades, atributos, tipos e regras de integridade.

## 6. DAOs necessários

Os DAOs abaixo são candidatos, condicionados à confirmação das entidades:

| DAO | Entidade | Responsabilidade esperada | Condição |
|---|---|---|---|
| `UsuarioDAO` | `Usuario` | Persistir, consultar e atualizar usuários; verificar unicidade e localizar por identificador de login. | Se o modelo multiusuário for confirmado. |
| `CredencialDAO` | `Credencial` | CRUD, listagem e consulta de credenciais; recuperar credenciais do usuário. | Após definir atributos e relacionamento. |
| `CategoriaDAO` | `Categoria` | CRUD e associação de categorias. | Somente se categorias forem requisito. |

Observações:

- não criar `HibpDAO`: HIBP é integração externa, não persistência;
- não criar DAO para análise de força: é regra de domínio/serviço;
- não criar DAO para criptografia: segurança é responsabilidade de `security`, chamada pelo Service;
- o `CredencialDAO` deve persistir o texto cifrado, nunca a senha em claro;
- as operações exatas dependem dos requisitos e do modelo de dados.

## 7. Dependências identificadas

| Origem | Dependências | Situação |
|---|---|---|
| `main` | Nenhuma declarada | Sem build e sem código |
| Protótipo HIBP | Java 17, Maven, Swing, `java.net.http`, SHA-1 | Implementado em branch separada |
| Agenda de Contatos | Java 21, JDBC, MySQL Connector/J, Eclipse | Referência externa |
| Documentação do PASSGUARDIAN | MySQL ou SQLite, HIBP, criptografia/hashing | Planejado, sem versões ou bibliotecas definidas |
| Ambiente atual | MySQL 8.0 instalado; JDK, Maven e Gradle ausentes | Build ainda não configurado |

Decisões de dependência pendentes:

- versão do JDK;
- Maven ou outro build;
- MySQL ou SQLite;
- Swing ou JavaFX;
- biblioteca de JSON ou parsing manual para HIBP;
- biblioteca de criptografia/hashing ou uso apenas do JDK;
- framework de testes;
- biblioteca de logging;
- política de configuração e segredos.

## 8. Problemas e decisões pendentes

### Bloqueadores

1. Requisitos não formalizados: não há casos de uso, regras de negócio ou critérios de aceitação.
2. Modelo de dados inexistente: sem DER, entidades, atributos, relacionamentos ou restrições.
3. Banco indefinido: MySQL ou SQLite altera DDL, conexão, migrações e testes.
4. Ambiente incompleto: JDK e Maven/Gradle ainda não estão instalados.
5. Protótipo em branch separada: é preciso definir como preservar e integrar o código HIBP.
6. Modelo de segurança indefinido: autenticação, hash da senha mestra, criptografia, gestão de chaves e recuperação.

### Decisões arquiteturais importantes

7. Ponto de entrada/composição: onde ficará a classe `main` e quem montará as dependências.
8. UI: Swing é usado no protótipo, mas não foi formalmente escolhido para o PASSGUARDIAN.
9. DAOs: interfaces com implementações JDBC ou classes concretas.
10. Transações: como o Service controlará transações e como o DAO receberá conexões.
11. Schema: DDL/migrações externas ou inicialização automática pela aplicação.
12. HIBP: quando consultar, como tratar falhas, se haverá cache e como preservar privacidade.
13. Testes e CI: framework, testes de integração, mocks da API e workflows.
14. Pacote e coordenadas: migrar de `br.edu` para `br.com.passwarriors.passguardian` e ajustar `groupId`/`artifactId`.
15. Escopo de gerenciamento de usuários: cadastro, login, alteração, exclusão, múltiplos usuários ou apenas um usuário local.

### Dívida técnica do protótipo HIBP

- a tela instancia `HashUtil` e `PwnedPasswords` diretamente;
- não há Controller, Service, DAO ou Model;
- a chamada HTTP ocorre na thread da interface;
- `HashUtil` converte `char[]` em `String`, mantendo a senha imutável em memória;
- `PwnedPasswords` não trata timeout, status HTTP ou resposta malformada;
- há dois métodos `main` (`Principal` e `TelaGuardian`);
- `TelaPrincipal` está vazia;
- `target/` está versionado;
- o `pom.xml` usa coordenadas e pacote diferentes do projeto atual.

## 9. Proposta de ordem de implementação

### Etapa 1 — Formalizar decisões e documentação

- definir escopo e requisitos funcionais/não funcionais;
- decidir MySQL ou SQLite;
- decidir multiusuário ou monousuário;
- definir entidades, atributos e relacionamentos;
- criar o DER;
- definir a política de segurança;
- escolher UI, build, JDK e estratégia de testes;
- documentar as decisões em `docs/architecture/` e `docs/requirements/`.

### Etapa 2 — Preservar e planejar a integração do protótipo

- manter `origin/HaveIBeenPwnedAPI` intacta;
- não fazer merge direto;
- portar `HashUtil` e `PwnedPasswords` para os pacotes novos;
- remover dependência da UI nas classes de hash/API;
- adicionar testes com respostas simuladas.

### Etapa 3 — Preparar ambiente e build

- instalar JDK e Maven;
- criar/ajustar o `pom.xml` com o pacote e as coordenadas corretas;
- configurar driver JDBC, se MySQL for escolhido;
- configurar testes;
- validar o banco escolhido.

### Etapa 4 — Modelo de domínio

- implementar `Usuario` e `Credencial`, se confirmados;
- definir invariantes e validações;
- criar testes unitários do modelo.

### Etapa 5 — Banco e persistência

- criar DDL/migrações;
- implementar a fábrica de conexões e o controle de transações;
- implementar `UsuarioDAO` e `CredencialDAO`;
- testar CRUD e mapeamento.

### Etapa 6 — Segurança

- implementar hash/verificação da senha mestra;
- implementar derivação de chave e criptografia das credenciais;
- definir gestão de chaves e recuperação;
- testar vetores, falhas e dados corrompidos.

### Etapa 7 — Serviços

- autenticação e cadastro de usuário;
- CRUD de credenciais;
- análise de força de senha;
- integração HIBP;
- testes de regras de negócio.

### Etapa 8 — Controllers

- criar controllers finos, sem SQL e sem criptografia;
- validar entradas e traduzir resultados para a UI;
- testes de coordenação.

### Etapa 9 — Interface e composição

- implementar telas e componentes;
- criar o ponto de entrada/composição das dependências;
- integrar o protótipo HIBP refatorado;
- garantir que chamadas HTTP não bloqueiem a interface.

### Etapa 10 — Integração, segurança e entrega

- testes integrados com banco;
- revisão de segurança;
- documentação final;
- empacotamento;
- CI, se aplicável.

## 10. Conclusão

A `main` está organizada como esqueleto, mas ainda não é implementável como sistema: faltam requisitos, modelo de dados, decisões de segurança, build e ambiente. O protótipo HIBP na branch `origin/HaveIBeenPwnedAPI` deve ser preservado e posteriormente portado para a arquitetura em camadas, não mesclado diretamente.

A ordem recomendada é: **decisões e documentação → modelo/DER → build e banco → DAOs → segurança → serviços → controllers → UI → integração final**.

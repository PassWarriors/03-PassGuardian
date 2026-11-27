# Banco de dados — PASSGUARDIAN

## Descrição

A pasta `database/` reúne os artefatos de modelagem e definição do banco de dados relacional do PASSGUARDIAN, previsto para MySQL ou SQLite. Ela documenta e versiona a estrutura, os dados iniciais e a evolução do esquema; o código Java de acesso fica em `src/main/java/.../dao/` e `.../database/`.

> **Status:** ainda não há esquema implementado. Os diretórios estão preparados para receber os scripts e modelos durante o desenvolvimento.

## Organização interna

| Diretório | Finalidade |
|---|---|
| `DER/` | Modelos de entidade-relacionamento (conceitual, lógico e relacional) e dicionário de dados. |
| `DDL/` | Scripts de definição da estrutura: criação de tabelas, chaves, índices, restrições e visões. |
| `DML/` | Scripts de carga e manipulação de dados de referência, demonstração ou teste. |
| `migrations/` | Alterações incrementais e versionadas do esquema, aplicadas em ordem. |
| `scripts/` | Consultas e rotinas SQL auxiliares de manutenção, verificação de integridade e apoio ao desenvolvimento. |
| `README.md` | Este guia. |

### `database/scripts/` e `scripts/database/`

São áreas diferentes:

- `database/scripts/` contém SQL versionado junto ao esquema, como consultas de diagnóstico e rotinas de manutenção.
- [`scripts/database/`](../scripts/database/) contém a automação executável que opera o banco, como backup, restauração e aplicação de scripts. Ela não substitui os artefatos SQL desta pasta.

## Tipos de arquivos

Scripts `.sql`, modelos editáveis (`.puml`, `.drawio`), imagens exportadas (`.svg`, `.png`) e documentação em `.md`. Os scripts devem indicar claramente o SGBD de destino quando houver diferenças entre MySQL e SQLite.

## Orientações de utilização

- Mantenha `DDL/` restrito à estrutura e `DML/` restrito a dados; não misture criação de tabelas com cargas de dados no mesmo script.
- Use nomes descritivos e ordenados, por exemplo `V001__criacao_tabela_usuarios.sql` em `migrations/`.
- Não edite uma migração já aplicada; crie uma nova para corrigir ou evoluir o esquema.
- Documente as diferenças entre MySQL e SQLite e teste os scripts nos dois SGBDs quando aplicável.
- Não inclua senhas reais, dados pessoais ou credenciais de produção em scripts versionados.
- Antes de scripts destrutivos, preveja backup e confirmação explícita.
- Mantenha o DER e o dicionário de dados atualizados em relação às migrações.

## Relação com o restante do projeto

A camada `dao` e a infraestrutura `database` em `src/` consomem o esquema definido aqui. Os scripts de [`scripts/database/`](../scripts/database/) automatizam a execução dos artefatos SQL. As decisões de modelagem e segurança devem ser explicadas em [`docs/architecture/`](../docs/architecture/) e [`docs/security/`](../docs/security/).

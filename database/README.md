# Banco de dados — PASSGUARDIAN

## Descrição

A pasta `database/` reúne os artefatos de modelagem e definição do banco de dados relacional do PASSGUARDIAN, implementado em MySQL 8. Ela documenta e versiona a estrutura, os dados iniciais e a evolução do esquema; o código Java de acesso fica em `src/main/java/.../dao/` e `.../database/`.

> **Status:** esquema implementado em `DDL/initial-schema.sql`, com migrações versionadas e DER atualizado. A criação completa do ambiente é automatizada por [`scripts/database/setup-database.sh`](../scripts/database/setup-database.sh).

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
- [`scripts/database/`](../scripts/database/) contém a automação executável usada para criar o banco: instância isolada, bancos, usuário DML, aplicação do schema e validação. Ela não substitui os artefatos SQL desta pasta.

## Tipos de arquivos

Scripts `.sql`, modelos editáveis (`.puml`, `.drawio`), imagens exportadas (`.svg`, `.png`) e documentação em `.md`. O SGBD de destino é MySQL 8; não há suporte a SQLite.

## Orientações de utilização

- Mantenha `DDL/` restrito à estrutura e `DML/` restrito a dados; não misture criação de tabelas com cargas de dados no mesmo script.
- Use nomes descritivos e ordenados, por exemplo `V001__initial_schema.sql` em `migrations/`.
- Não edite uma migração já aplicada; crie uma nova para corrigir ou evoluir o esquema.
- Teste os scripts em MySQL 8 antes de considerá-los validados.
- Não inclua senhas reais, dados pessoais ou credenciais de produção em scripts versionados.
- Antes de scripts destrutivos, preveja backup e confirmação explícita.
- Mantenha o DER e o dicionário de dados atualizados em relação às migrações.

## Relação com o restante do projeto

A camada `dao` e a infraestrutura `database` em `src/` consomem o esquema definido aqui. Os scripts de [`scripts/database/`](../scripts/database/) automatizam a execução dos artefatos SQL. As decisões de modelagem e segurança devem ser explicadas em [`docs/architecture/`](../docs/architecture/) e [`docs/security/`](../docs/security/).

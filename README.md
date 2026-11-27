# Projeto03-PassGuardian

**PASSGUARDIAN** é um gerenciador de senhas desktop desenvolvido em Java pela startup fictícia **PASSWARRIORS**, como projeto da disciplina de Programação Orientada a Objetos.

> **Status:** o repositório está em fase de organização e documentação. A estrutura de diretórios foi preparada, mas ainda não há código-fonte, banco de dados ou build configurado.

## Objetivo

Centralizar o armazenamento e a organização de credenciais, com foco na proteção dos dados por meio de criptografia, autenticação e análise de segurança das senhas.

## Funcionalidades previstas

- Cadastro, autenticação e gerenciamento de usuários.
- Armazenamento e organização de credenciais.
- Criptografia e proteção das senhas armazenadas.
- Análise da segurança e da força das senhas.
- Verificação de vazamentos com a API Have I Been Pwned (HIBP), utilizando o método k-Anonymity.
- Persistência em MySQL ou SQLite.

> Essas funcionalidades são planejadas e ainda não estão implementadas.

## Organização do repositório

| Diretório | Responsabilidade |
|---|---|
| [`src/`](src/README.md) | Código-fonte Java, recursos internos e testes. |
| [`database/`](database/README.md) | Modelos, scripts SQL e migrações do banco. |
| [`docs/`](docs/README.md) | Documentação técnica, requisitos, arquitetura e UI/UX. |
| [`resources/`](resources/README.md) | Materiais visuais originais do projeto. |
| [`scripts/`](scripts/README.md) | Automação auxiliar de desenvolvimento e banco. |
| [`support/`](support/README.md) | Materiais complementares de estudo e consulta. |

Os detalhes de cada área, incluindo a função dos subdiretórios e as orientações de uso, estão nos READMEs indicados acima.

## Documentação

A documentação do projeto está centralizada em [`docs/`](docs/README.md). O README principal apresenta apenas a visão geral; decisões arquiteturais, requisitos, modelos e materiais de interface devem ser registrados na pasta correspondente.

## Estado atual

Apenas a estrutura de diretórios e a documentação foram preparadas. Nenhuma classe Java, dependência, configuração de build ou funcionalidade foi criada até o momento.

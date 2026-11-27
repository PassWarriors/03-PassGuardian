# Scripts — PASSGUARDIAN

## Descrição

A pasta `scripts/` reúne automações auxiliares para desenvolvimento, manutenção e operação do PASSGUARDIAN. Os scripts não fazem parte do código da aplicação e não substituem os artefatos SQL versionados em [`database/`](../database/README.md); eles automatizam tarefas repetitivas ao redor deles.

> **Status:** a estrutura está preparada, mas ainda não há scripts implementados. A criação dependerá do build, do banco e do ambiente de desenvolvimento definidos.

## Organização interna

| Diretório | Finalidade |
|---|---|
| `database/` | Automação do banco: backup, restauração, criação de ambiente local, aplicação de DDL/migrações e carga de dados de teste. |
| `development/` | Apoio ao desenvolvimento: preparação do ambiente, compilação, execução de testes, verificação de estilo e limpeza de artefatos. |
| `README.md` | Este guia. |

## Tipos de arquivos

Scripts de shell (`.sh`), arquivos em lote ou PowerShell (`.bat`, `.ps1`) e pequenos wrappers de execução. Podem existir modelos de configuração sem valores sensíveis, mas não credenciais reais. Evite duplicar SQL de `database/`; referencie os arquivos originais.

## Orientações de utilização

- Cada script deve ter um cabeçalho com objetivo, pré-requisitos, parâmetros e exemplo de uso.
- Use caminhos relativos à raiz do repositório para funcionar em diferentes máquinas.
- Scripts destrutivos, como reset de banco ou remoção de dados, devem exigir confirmação explícita e informar o ambiente afetado.
- Leia configurações e credenciais de variáveis de ambiente; nunca as fixe no código.
- Interrompa a execução em caso de erro e retorne código de saída adequado.
- Documente diferenças entre Linux, macOS e Windows quando houver mais de uma versão.
- Não coloque lógica de negócio do PASSGUARDIAN nos scripts.

## Relação com o restante do projeto

Os scripts de `database/` executam os artefatos de [`database/`](../database/README.md). Os scripts de `development/` apoiam a compilação e os testes de [`src/`](../src/README.md), quando o build estiver configurado. Orientações permanentes de uso devem ser registradas em [`docs/`](../docs/README.md), e não apenas no cabeçalho dos scripts.

# Documentação — PASSGUARDIAN

## Descrição

A pasta `docs/` reúne a documentação técnica e de produto do PASSGUARDIAN. Seu conteúdo registra o problema, as decisões, os requisitos, os modelos e as definições de interface que orientam o desenvolvimento — sem substituir o código-fonte ou os artefatos de banco de dados.

> **Status:** a estrutura está preparada para receber a documentação. Os documentos serão adicionados gradualmente; não há implementação de funcionalidades nesta pasta.

## Organização interna

| Diretório | Finalidade |
|---|---|
| `architecture/` | Visão geral da arquitetura, separação de camadas, decisões de projeto e diagramas de componentes. |
| `requirements/` | Escopo, requisitos funcionais e não funcionais, histórias de usuário, critérios de aceitação e rastreabilidade. |
| `security/` | Modelo de ameaças, política de criptografia e hashing, gestão de chaves, privacidade e análise da integração HIBP/k-Anonymity. |
| `diagrams/` | Diagramas de apoio que não sejam modelos UML formais, como fluxos de navegação, visão de integração e mapas de dependências. |
| `uml/` | Modelos UML formais: casos de uso, classes, sequência, atividades e estados. |
| `presentations/` | Slides, roteiros de demonstração e materiais de apresentação do projeto. |
| `ui-ux/` | Wireframes, mockups e protótipos da interface, organizados em `wireframes/`, `mockups/` e `prototypes/`. |
| `README.md` | Este guia da documentação. |

### Limites entre as pastas

- `architecture/` explica a solução e suas decisões; `uml/` formaliza os modelos; `diagrams/` contém diagramas de comunicação e apoio que não se enquadram nas categorias UML.
- O DER e os artefatos de modelagem do banco ficam em [`database/DER/`](../database/DER/), não em `docs/`.
- As definições de interface ficam em `ui-ux/`; a implementação correspondente pertence a `src/main/java/.../ui/`.

## Tipos de arquivos

Documentos em Markdown (`.md`), fontes editáveis de diagramas (`.puml`, `.drawio`), imagens exportadas (`.svg`, `.png`), PDFs e apresentações (`.pptx`, `.pdf`). Sempre que possível, mantenha o arquivo-fonte editável junto da versão exportada.

## Orientações de utilização

- Nomeie os arquivos de forma descritiva e em português, por exemplo `requisitos-funcionais.md` ou `diagrama-classes.puml`.
- Registre decisões e requisitos no momento em que forem definidos; não deixe a documentação desatualizada em relação ao comportamento planejado ou implementado.
- Não armazene senhas, chaves, dados pessoais reais ou credenciais de serviços.
- Ao alterar um diagrama, atualize também sua imagem exportada, se houver.
- Indique claramente o que é planejado e o que já foi implementado.

## Relação com o restante do projeto

`docs/requirements/` e `docs/architecture/` orientam a organização de `src/`; `docs/security/` define as regras que deverão ser aplicadas em `src/security/` e na integração HIBP; `docs/ui-ux/` serve de base para as telas e componentes em `src/main/java/.../ui/`. O README principal do repositório oferece apenas a visão geral e aponta para esta documentação.

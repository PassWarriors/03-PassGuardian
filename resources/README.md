# Recursos — PASSGUARDIAN

## Descrição

A pasta `resources/` da raiz armazena os materiais visuais e gráficos originais do projeto: ícones, imagens e fontes usados no design, na documentação e na comunicação do PASSGUARDIAN. Ela funciona como acervo de origem, não como pasta carregada diretamente pela aplicação.

> **Importante:** recursos necessários em tempo de execução ficam em [`src/main/resources/`](../src/main/resources/). Esta pasta não é adicionada ao classpath nem empacotada no aplicativo.

## Organização interna

| Diretório | Finalidade |
|---|---|
| `icons/` | Ícones, logotipo, ícone do aplicativo e variações de tamanho/formato. |
| `images/` | Imagens ilustrativas, capturas de tela, planos de fundo e materiais de divulgação. |
| `fonts/` | Arquivos de fonte e respectivas licenças de uso. |
| `README.md` | Este guia. |

## Tipos de arquivos

Arquivos editáveis e exports em `.svg`, `.png`, `.jpg`, `.webp`, `.ttf`, `.otf` e `.woff2`, além de licenças e notas de atribuição em `.md` ou `.txt`. Evite armazenar arquivos temporários, versões duplicadas sem identificação ou artefatos gerados por build.

## Orientações de utilização

- Mantenha nesta pasta o arquivo original e a versão de maior qualidade; quando um recurso for usado pela aplicação, coloque em `src/main/resources/` apenas a cópia otimizada necessária.
- Use nomes descritivos e consistentes, como `icon-lock.svg`, `logo-passguardian.png` e `font-interface-regular.ttf`.
- Registre a origem, a licença e as condições de uso de fontes e imagens de terceiros.
- Não armazene dados sensíveis, capturas com credenciais reais ou material sem permissão de uso.
- Evite duplicar o mesmo arquivo em `resources/` e `src/main/resources/`; a duplicação deve existir apenas quando houver diferença real de formato ou otimização.

## Relação com o restante do projeto

Os materiais de `docs/ui-ux/` podem referenciar imagens daqui. As versões efetivamente carregadas pela interface devem ser copiadas para `src/main/resources/icons/`, `images/` ou `styles/`, conforme o tipo. A pasta `resources/` não interfere na compilação nem na execução.

# Código-fonte — PASSGUARDIAN

## Descrição

A pasta `src/` concentra todo o código Java, os recursos internos da aplicação e os testes automatizados. A organização segue a separação em `src/main/` (código de produção) e `src/test/` (testes), no layout convencional de projetos Java.

> **Status:** a estrutura de pacotes está preparada, mas ainda não contém classes. O build ainda não foi configurado e não há `pom.xml` no repositório.

## Organização interna

### `src/main/java/br/com/passwarriors/passguardian/`

| Pacote | Responsabilidade |
|---|---|
| `config/` | Configurações de inicialização e carregamento de parâmetros da aplicação. |
| `controller/` | Controladores MVC que recebem eventos da interface e coordenam serviços. |
| `dao/` | Acesso a dados: consultas, operações CRUD e mapeamento entre banco e modelo. |
| `database/` | Conexões, transações e infraestrutura comum de persistência para MySQL/SQLite. |
| `integration/hibp/` | Integração com a API Have I Been Pwned, incluindo o fluxo de k-Anonymity. |
| `model/` | Entidades de domínio, objetos de valor e enumerações do sistema. |
| `security/crypto/` | Criptografia e descriptografia dos dados sensíveis. |
| `security/hashing/` | Geração e verificação de hashes de senhas. |
| `service/` | Regras de negócio e casos de uso que articulam modelo, persistência, segurança e integrações. |
| `ui/components/` | Componentes reutilizáveis da interface desktop. |
| `ui/screens/` | Telas e fluxos visuais da aplicação. |
| `util/` | Utilitários gerais, sem regras de negócio específicas do domínio. |

A direção de dependências prevista é `ui` → `controller` → `service` → `dao`/`database`/`integration`, com `model` compartilhado e `security` utilizado pelos serviços. `util` deve permanecer independente das camadas de domínio.

### `src/main/resources/`

| Diretório | Finalidade |
|---|---|
| `config/` | Arquivos de configuração empacotados com a aplicação, sem credenciais. |
| `icons/` | Ícones carregados diretamente pela interface. |
| `images/` | Imagens usadas em tempo de execução. |
| `styles/` | Folhas de estilo e definições visuais da aplicação. |

Esses recursos são os efetivamente consumidos pelo aplicativo. Os originais e materiais de design permanecem em [`resources/`](../resources/README.md).

### `src/test/java/br/com/passwarriors/passguardian/`

| Pacote | Finalidade |
|---|---|
| `dao/` | Testes da persistência e das consultas. |
| `integration/hibp/` | Testes da integração com o HIBP. |
| `security/` | Testes de criptografia, hashing e proteção de dados. |
| `service/` | Testes das regras de negócio e casos de uso. |

Os pacotes de teste devem espelhar os pacotes testados. Novos testes devem ser adicionados à medida que as classes correspondentes forem implementadas.

## Tipos de arquivos

Arquivos `.java` em `main` e `test`; arquivos de configuração, ícones, imagens e estilos em `src/main/resources/`. Não armazene binários compilados, bibliotecas `.jar`, arquivos de IDE ou documentação extensa nesta pasta.

## Orientações de utilização

- Respeite o pacote-base `br.com.passwarriors.passguardian` e mantenha cada classe no pacote correspondente à sua responsabilidade.
- Não coloque regras de negócio em telas ou controladores, nem SQL na interface.
- Mantenha credenciais e chaves fora do código e dos arquivos versionados.
- Preserve os arquivos `.gitkeep` nos pacotes ainda vazios; eles mantêm a estrutura no Git até a chegada das classes.
- Ao usar um recurso visual, copie para `src/main/resources/` apenas a versão necessária e mantenha o original em `resources/`.
- A documentação de arquitetura, requisitos e segurança fica em [`docs/`](../docs/README.md), não dentro dos pacotes Java.

## Relação com o restante do projeto

O código em `src/` implementará os requisitos documentados em `docs/`, usará os artefatos de [`database/`](../database/README.md) por meio da camada de persistência e será apoiado pelos scripts de [`scripts/`](../scripts/README.md). A configuração de build deverá ser adicionada na raiz quando o processo de implementação for iniciado.

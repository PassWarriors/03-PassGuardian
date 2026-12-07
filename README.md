# PassGuardian

Gerenciador de senhas em **Java 21**, **MySQL 8**, JDBC puro e criptografia AES-GCM, com **interface Swing** e **modo terminal**.

A autenticação de usuários fica em outro repositório. Este módulo **não exibe tela de login**: ele abre diretamente no cofre usando uma sessão local configurável. A versão completa anterior (cofres, categorias, HIBP, Argon2id, KEK/DEK e 99 testes) continua no histórico do Git.

**Versão atual:** 1.3.0 — 2026-12-06

## Funcionalidades

- Abrir direto no cofre, sem tela de login.
- Usar uma sessão local configurável por variáveis de ambiente.
- Adicionar, listar, pesquisar, alterar e excluir credenciais.
- Reajustar o `AUTO_INCREMENT` ao excluir, reutilizando o ID da credencial removida quando ela era a de maior ID.
- Mostrar uma senha sob demanda.
- Copiar a senha revelada e limpar a área de transferência após 30 segundos.
- Interface Swing com busca instantânea, atalhos e menu de contexto.
- Manter o modo terminal original funcionando.
- Criptografar as senhas com AES-256-GCM.
- Guardar apenas o hash da senha local para validar o perfil.

## Tecnologias

| Item | Uso |
|---|---|
| Java | 21 |
| Banco | MySQL 8 |
| Persistência | JDBC puro com `PreparedStatement` |
| Criptografia | PBKDF2-HMAC-SHA256 + AES-256-GCM |
| Autenticação | Externa, em outro repositório; este módulo usa sessão local |
| Interface | Swing (Nimbus) e terminal |
| Build | `javac` + scripts `build.sh`, `run.sh` e `run-swing.sh`; projeto Java SE com Ant no NetBeans |

Sem Maven, Spring, Hibernate ou JPA. A interface gráfica usa apenas a biblioteca padrão do JDK.

## Estrutura

```text
03-PassGuardian/
├── .classpath
├── .project
├── build.sh
├── run.sh
├── run-swing.sh
├── build.xml
├── manifest.mf
├── nbproject/
│   ├── build-impl.xml
│   ├── project.properties
│   └── project.xml
├── lib/
│   └── mysql-connector-j-8.4.0.jar
├── scripts/
│   └── mysql-isolado.sh
└── src/br/com/passwarriors/passguardian/
    ├── principal/
    │   ├── Principal.java        # entrada do console
    │   └── PrincipalSwing.java   # entrada da interface gráfica
    ├── conexao/Conexao.java
    ├── conexao/InicializadorBanco.java
    ├── modelo/Usuario.java
    ├── modelo/Credencial.java
    ├── dao/UsuarioDAO.java
    ├── dao/CredencialDAO.java
    ├── controle/PassGuardianController.java
    ├── controle/SessaoLocal.java
    ├── seguranca/Criptografia.java
    ├── visao/PassGuardianView.java
    └── visao/swing/
        ├── EstiloSwing.java
        ├── DialogoCredencial.java
        ├── DialogoSenha.java
        ├── PainelCredenciais.java
        └── JanelaPrincipal.java
```

São 17 classes: 12 de núcleo/entrada e 5 da interface Swing.

## Banco de dados

Por padrão, a aplicação usa:

```text
Host:  127.0.0.1
Porta: 3307
Usuário: root
Senha:   (vazia)
Banco:  dbPassGuardian
```

Essas configurações ficam em `src/br/com/passwarriors/passguardian/conexao/Conexao.java`, nas constantes `HOST`, `PORTA`, `USUARIO` e `SENHA`.

A tabela `tbUsuario` continua existindo para guardar o perfil local, os salts e o vínculo das credenciais. O login não é feito pela interface: o perfil é aberto automaticamente no início da execução.

Na primeira execução, o sistema pergunta se pode criar o banco `dbPassGuardian` e as tabelas. Ele não altera nem remove bancos existentes. A pergunta aparece no console ou em uma caixa de diálogo na interface Swing.

> Os IDs das credenciais são gerados pelo `AUTO_INCREMENT` do MySQL. Ao excluir, o PassGuardian reajusta o contador para `MAX(id) + 1`: se a credencial de maior ID for removida, a próxima inserção reutiliza esse ID; se a tabela ficar vazia, o próximo ID volta a ser 1. O ajuste exige permissão `ALTER` sobre `tbCredencial`.

### MySQL isolado de desenvolvimento

Se você não tiver um MySQL local configurado, use o script incluído:

```bash
./scripts/mysql-isolado.sh start
```

Ele inicia uma instância própria em `127.0.0.1:3307`, com root sem senha, e guarda os dados em `/tmp`. Para parar:

```bash
./scripts/mysql-isolado.sh stop
```

Se o seu MySQL estiver em outra porta ou exigir senha, altere as constantes de `Conexao.java`.

## Perfil local

Como não há tela de login, o PassGuardian usa um perfil local para abrir o cofre e derivar a chave AES. O perfil padrão é:

| Campo | Valor padrão |
|---|---|
| E-mail | `root` |
| Senha local | `toor` |
| Nome exibido | `Perfil local` |

Se o perfil ainda não existir no banco, ele é criado automaticamente na primeira abertura. Se já existir, a senha configurada precisa corresponder ao hash salvo.

### Credencial de demonstração

Na base demo local, o perfil `root` tem a credencial `RogerAulaDePOO` no ID 1:

| Campo | Valor |
|---|---|
| Serviço | `RogerAulaDePOO` |
| Login | `roger` |
| Senha | `GitInitGitCommitGitPush` |
| Observações | `Credencial de demonstração da aula de POO.` |

O próximo ID da tabela permanece em 2. Os dados são fictícios e servem apenas para testes locais.

Para usar outro perfil, defina as variáveis antes de executar:

```bash
export PASSGUARDIAN_EMAIL="meu-perfil@local"
export PASSGUARDIAN_SENHA="uma-senha-local-forte"
export PASSGUARDIAN_NOME="Meu perfil"
./run-swing.sh
```

Também é possível passar as mesmas chaves como propriedades da JVM:

```bash
java -DPASSGUARDIAN_EMAIL="meu-perfil@local" \
     -DPASSGUARDIAN_SENHA="uma-senha-local-forte" \
     -DPASSGUARDIAN_NOME="Meu perfil" \
     -cp "bin:lib/mysql-connector-j-8.4.0.jar" \
     br.com.passwarriors.passguardian.principal.PrincipalSwing
```

> A autenticação real deve ser feita pelo sistema externo. Neste módulo, o perfil local serve para abrir o cofre e manter a chave em memória; a senha padrão `toor` é apenas para demonstração.

## Como executar

### Interface Swing

```bash
./scripts/mysql-isolado.sh start   # se o MySQL ainda não estiver rodando
./build.sh
./run-swing.sh
```

A interface precisa de um ambiente gráfico (`DISPLAY`). Ela abre diretamente em **Minhas credenciais**, sem passar por login.

### Pelo terminal

```bash
./scripts/mysql-isolado.sh start   # se o MySQL ainda não estiver rodando
./build.sh
./run.sh
```

O terminal também abre direto no menu de credenciais.

### Pelo Apache NetBeans

O projeto já vem com a configuração nativa de projeto **Java SE com Ant** (`nbproject/`), biblioteca MySQL e classe principal configuradas.

1. Abra o NetBeans.
2. Escolha **File > Open Project**.
3. Selecione a pasta `03-PassGuardian`.
4. O NetBeans deve reconhecer o projeto **PassGuardian** (ícone de projeto Java com Ant).
5. A classe principal já está configurada como:
   `br.com.passwarriors.passguardian.principal.PrincipalSwing`.
6. Clique em **Run** (F6). O NetBeans compila e abre a interface Swing diretamente no cofre.

Para executar o **modo terminal** dentro do NetBeans, abra **Window > IDE Tools > Terminal**, vá até a pasta do projeto e rode:

```bash
./build.sh
./run.sh
```

O terminal embutido oferece um console real, então `System.console()` libera a leitura mascarada da senha das credenciais. Ao executar a classe `Principal` diretamente no painel **Output**, a senha digitada fica visível.

> Se o NetBeans abrir uma versão antiga do projeto ou não reconhecer a pasta `nbproject`, feche o projeto e use **File > Open Project** novamente. Não é necessário importar como projeto Eclipse.

### Pelo Eclipse

O projeto já contém `.project` e `.classpath`. Use **File > Import > Existing Projects into Workspace** e selecione a pasta. Escolha `PrincipalSwing` ou `Principal` na configuração de execução, conforme a interface desejada.

## Primeiro uso

1. Abra a aplicação com `./run-swing.sh` ou pelo NetBeans.
2. Clique em **Adicionar** e informe serviço, login e senha.
3. Use a busca para filtrar por serviço, login ou observação.
4. Selecione uma linha e use **Mostrar senha**, **Editar** ou **Excluir**.

Atalhos: `Ctrl+N` adiciona, `Ctrl+F` foca a busca, `F2` edita, `Enter` mostra a senha e `Delete` exclui.

No terminal, use o menu numérico para adicionar, listar, pesquisar, alterar, excluir ou mostrar senhas.

## Segurança

- A autenticação de usuários é responsabilidade do sistema externo; este módulo abre uma sessão local para acessar o cofre.
- A senha local não é armazenada. O banco guarda um hash PBKDF2-HMAC-SHA256 com 210.000 iterações e salt aleatório.
- A chave AES-256 é derivada da senha local com um salt separado e existe apenas em memória durante a sessão.
- Cada credencial usa AES-GCM com IV aleatório de 12 bytes e tag de 128 bits.
- As consultas de credenciais sempre incluem o `usuario_id`, mantendo o vínculo com o perfil local.
- Na interface Swing, as senhas aparecem mascaradas por padrão. O botão **Mostrar** é uma ação explícita.
- Ao copiar uma senha, a área de transferência é limpa após 30 segundos caso ainda contenha o valor copiado.
- O usuário `root` do MySQL é usado apenas para simplificar o ambiente acadêmico local. Em um ambiente real, use um usuário restrito com permissões somente sobre `dbPassGuardian`.
- Este é um projeto acadêmico. Ele não implementa recuperação de conta, compartilhamento, auditoria, bloqueio por tentativas ou proteção contra um atacante com acesso à máquina.

## Histórico

| Versão | Data | Mudança |
|---|---|---|
| 1.3.0 | 2026-12-06 | Reajusta o `AUTO_INCREMENT` ao excluir credenciais, permitindo reutilizar o ID da última credencial removida e voltar ao ID 1 quando a tabela fica vazia. |
| 1.2.1 | 2026-12-06 | Atualiza a credencial demo para `RogerAulaDePOO`, com login `roger` e a senha `GitInitGitCommitGitPush`. |
| 1.2.0 | 2026-12-06 | Remove a tela de login e abre direto no cofre com sessão local configurável; exclui a pasta de testes vazia. |
| 1.1.0 | 2026-12-06 | Interface Swing completa com login, cadastro, CRUD, busca, revelação e cópia de senhas, preservando o modo terminal. |
| 1.0.2 | 2026-12-06 | Conta demo `root` / `toor`, credencial `Whatsapp` no ID 1 e documentação do `AUTO_INCREMENT`. |
| 1.0.1 | 2026-12-06 | Suporte nativo ao Apache NetBeans com projeto Java SE/Ant, biblioteca e classe principal pré-configuradas. |
| 1.0.0 | 2026-12-06 | Reescrita mínima em Java puro: 10 classes, login e CRUD de credenciais com PBKDF2 e AES-GCM. |
| 0.2.0 | 2026-12-01 | Arquitetura completa com cofres, categorias, HIBP, Argon2id, KEK/DEK, interface de console e 99 testes. Tag `v0.2.0-arquitetura-completa`. |

## Licença

Consulte o arquivo [LICENSE](LICENSE).

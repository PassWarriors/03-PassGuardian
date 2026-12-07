# PassGuardian

Gerenciador de senhas em **Java 21**, **MySQL 8**, JDBC puro e criptografia AES-GCM, com **interface Swing** e **modo terminal**.

O projeto foi reescrito no estilo da Agenda de Contatos: poucas classes, fluxo direto e menus simples. A versão completa anterior (cofres, categorias, HIBP, Argon2id, KEK/DEK e 99 testes) continua no histórico do Git. A interface Swing reaproveita o mesmo controlador e os mesmos DAOs do console, sem duplicar regras de negócio.

**Versão atual:** 1.1.0 — 2026-12-06

## Funcionalidades

- Criar conta com nome, e-mail e senha mestra.
- Entrar e sair da conta.
- Adicionar, listar, pesquisar, alterar e excluir credenciais.
- Mostrar uma senha sob demanda.
- Copiar a senha revelada e limpar a área de transferência após 30 segundos.
- Interface Swing com busca instantânea, atalhos e menu de contexto.
- Manter o modo terminal original funcionando.
- Isolar as credenciais por usuário.
- Criptografar as senhas com AES-256-GCM.
- Guardar apenas o hash da senha mestra para autenticação.

## Tecnologias

| Item | Uso |
|---|---|
| Java | 21 |
| Banco | MySQL 8 |
| Persistência | JDBC puro com `PreparedStatement` |
| Criptografia | PBKDF2-HMAC-SHA256 + AES-256-GCM |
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
    ├── seguranca/Criptografia.java
    ├── visao/PassGuardianView.java
    └── visao/swing/
        ├── EstiloSwing.java
        ├── PainelLogin.java
        ├── DialogoCadastro.java
        ├── DialogoCredencial.java
        ├── DialogoSenha.java
        ├── PainelCredenciais.java
        └── JanelaPrincipal.java
```

São 18 classes: 10 na base de negócio/console e 8 novas para a interface Swing, incluindo o novo ponto de entrada.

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

Na primeira execução, o sistema pergunta se pode criar o banco `dbPassGuardian` e as tabelas `tbUsuario` e `tbCredencial`. Ele não altera nem remove bancos existentes. A pergunta aparece tanto no console quanto em uma caixa de diálogo na interface Swing.

> Os IDs das credenciais são gerados pelo `AUTO_INCREMENT` do MySQL. Excluir registros não reinicia o contador; para recomeçar no ID 1, é necessário truncar a tabela `tbCredencial` com a aplicação fechada.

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

## Como executar

### Interface Swing

```bash
./scripts/mysql-isolado.sh start   # se o MySQL ainda não estiver rodando
./build.sh
./run-swing.sh
```

A interface precisa de um ambiente gráfico (`DISPLAY`). O script verifica se o projeto foi compilado e avisa caso o `DISPLAY` não esteja definido.

### Pelo terminal

```bash
./scripts/mysql-isolado.sh start   # se o MySQL ainda não estiver rodando
./build.sh
./run.sh
```

### Pelo Apache NetBeans

O projeto já vem com a configuração nativa de projeto **Java SE com Ant** (`nbproject/`), biblioteca MySQL e classe principal configuradas.

1. Abra o NetBeans.
2. Escolha **File > Open Project**.
3. Selecione a pasta `03-PassGuardian`.
4. O NetBeans deve reconhecer o projeto **PassGuardian** (ícone de projeto Java com Ant).
5. A classe principal já está configurada como:
   `br.com.passwarriors.passguardian.principal.PrincipalSwing`.
6. Clique em **Run** (F6). O NetBeans compila para `bin/` e abre a interface Swing.

Para executar o **modo terminal** dentro do NetBeans, abra **Window > IDE Tools > Terminal**, vá até a pasta do projeto e rode:

```bash
./build.sh
./run.sh
```

O terminal embutido oferece um console real, então `System.console()` libera a leitura mascarada da senha. Ao executar a classe `Principal` diretamente no painel **Output**, a senha fica visível.

> Se o NetBeans abrir uma versão antiga do projeto ou não reconhecer a pasta `nbproject`, feche o projeto e use **File > Open Project** novamente. Não é necessário importar como projeto Eclipse.

### Pelo Eclipse

O projeto já contém `.project` e `.classpath`. Use **File > Import > Existing Projects into Workspace** e selecione a pasta. Escolha `PrincipalSwing` ou `Principal` na configuração de execução, conforme a interface desejada.

## Conta de demonstração

A base local de desenvolvimento está configurada com a conta:

| Campo | Valor |
|---|---|
| E-mail | `root` |
| Senha mestra | `toor` |
| Credenciais | 1 — `Whatsapp` (ID 1; próximo ID 2) |

A credencial de demonstração serve para testar listagem, busca, revelação e cópia. O cadastro pela interface continua exigindo e-mail com `@` e senha mestra de pelo menos 8 caracteres.

> As credenciais `root` / `toor` são deliberadamente fracas e servem apenas para demonstração local. Não use esse padrão em produção.

## Primeiro uso

### Pela interface Swing

1. Abra a aplicação com `./run-swing.sh` ou pelo NetBeans.
2. Clique em **Criar conta** e informe nome, e-mail e senha mestra.
3. Entre com o e-mail e a senha cadastrados.
4. Use **Adicionar** para incluir uma credencial.
5. Use a busca para filtrar por serviço, login ou observação.
6. Selecione uma linha e use **Mostrar senha**, **Editar** ou **Excluir**.

Atalhos: `Ctrl+N` adiciona, `Ctrl+F` foca a busca, `F2` edita, `Enter` mostra a senha e `Delete` exclui.

### Pelo terminal

1. Escolha `1 - Criar conta`.
2. Informe nome, e-mail e uma senha mestra com pelo menos 8 caracteres.
3. Escolha `2 - Entrar` e use o mesmo e-mail e senha.
4. No menu principal, escolha `1 - Adicionar credencial`.
5. Use `2 - Listar credenciais` para ver os registros com a senha mascarada.
6. Use `6 - Mostrar senha` para revelar uma senha específica.

## Segurança

- A senha mestra não é armazenada. O banco guarda um hash PBKDF2-HMAC-SHA256 com 210.000 iterações e salt aleatório.
- A chave AES-256 é derivada da senha mestra com um salt separado e existe apenas em memória durante a sessão.
- Cada credencial usa AES-GCM com IV aleatório de 12 bytes e tag de 128 bits.
- As consultas de credenciais sempre incluem o `usuario_id`, evitando acesso cruzado entre contas.
- Na interface Swing, as senhas aparecem mascaradas por padrão. O botão **Mostrar** é uma ação explícita.
- Ao copiar uma senha, a área de transferência é limpa após 30 segundos caso ainda contenha o valor copiado.
- O usuário `root` do MySQL é usado apenas para simplificar o ambiente acadêmico local. Em um ambiente real, use um usuário restrito com permissões somente sobre `dbPassGuardian`.
- Este é um projeto acadêmico. Ele não implementa recuperação de conta, compartilhamento, auditoria, bloqueio por tentativas ou proteção contra um atacante com acesso à máquina.

## Histórico

| Versão | Data | Mudança |
|---|---|---|
| 1.1.0 | 2026-12-06 | Interface Swing completa com login, cadastro, CRUD, busca, revelação e cópia de senhas, preservando o modo terminal. |
| 1.0.2 | 2026-12-06 | Conta demo `root` / `toor`, credencial `Whatsapp` no ID 1 e documentação do `AUTO_INCREMENT`. |
| 1.0.1 | 2026-12-06 | Suporte nativo ao Apache NetBeans com projeto Java SE/Ant, biblioteca e classe principal pré-configuradas. |
| 1.0.0 | 2026-12-06 | Reescrita mínima em Java puro: 10 classes, login e CRUD de credenciais com PBKDF2 e AES-GCM. |
| 0.2.0 | 2026-12-01 | Arquitetura completa com cofres, categorias, HIBP, Argon2id, KEK/DEK, interface de console e 99 testes. Tag `v0.2.0-arquitetura-completa`. |

## Licença

Consulte o arquivo [LICENSE](LICENSE).

# PassGuardian

Gerenciador de senhas para terminal, escrito em **Java 21** com **MySQL 8**, JDBC e criptografia AES-GCM.

O projeto foi reescrito no estilo da Agenda de Contatos: poucas classes, fluxo direto e menus simples. A versão completa anterior (cofres, categorias, HIBP, Argon2id, KEK/DEK e 99 testes) continua no histórico do Git.

**Versão atual:** 1.0.0 — 2026-12-06

## Funcionalidades

- Criar conta com nome, e-mail e senha mestra.
- Entrar e sair da conta.
- Adicionar, listar, pesquisar, alterar e excluir credenciais.
- Mostrar uma senha sob demanda.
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
| Interface | Terminal |
| Build | `javac` + scripts `build.sh` e `run.sh` |

Sem Maven, Spring, Hibernate ou JPA.

## Estrutura

```text
03-PassGuardian/
├── .classpath
├── .project
├── build.sh
├── run.sh
├── lib/
│   └── mysql-connector-j-8.4.0.jar
├── scripts/
│   └── mysql-isolado.sh
└── src/br/com/passwarriors/passguardian/
    ├── principal/Principal.java
    ├── conexao/Conexao.java
    ├── conexao/InicializadorBanco.java
    ├── modelo/Usuario.java
    ├── modelo/Credencial.java
    ├── dao/UsuarioDAO.java
    ├── dao/CredencialDAO.java
    ├── controle/PassGuardianController.java
    ├── seguranca/Criptografia.java
    └── visao/PassGuardianView.java
```

São 10 classes: uma para o ponto de entrada, duas de conexão, duas de modelo, duas de DAO, uma de controle, uma de criptografia e uma de visão.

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

Na primeira execução, o sistema pergunta se pode criar o banco `dbPassGuardian` e as tabelas `tbUsuario` e `tbCredencial`. Ele não altera nem remove bancos existentes.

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

### Pelo terminal

```bash
./scripts/mysql-isolado.sh start   # se o MySQL ainda não estiver rodando
./build.sh
./run.sh
```

### Pelo Apache NetBeans

1. Abra o NetBeans.
2. Escolha **File > Open Project** (ou **File > Import Project > Eclipse Project**, conforme a versão).
3. Selecione a pasta `03-PassGuardian`.
4. Confirme a importação do projeto Eclipse `PassGuardian`, com as pastas `src` e `lib`.
5. Confirme a classe principal:
   `br.com.passwarriors.passguardian.principal.Principal`.
6. Para compilar e executar, abra **Window > IDE Tools > Terminal** e rode:

```bash
./build.sh
./run.sh
```

> O PassGuardian é interativo. Se você usar o botão **Run** e a aplicação abrir no painel **Output**, o painel pode não aceitar digitação e o programa parecerá travado. Use o Terminal embutido para ter entrada de teclado e senha mascarada.

Se o NetBeans não reconhecer o projeto Eclipse, crie um projeto **Java with Existing Sources**, adicione `src` como pasta de código, `lib/mysql-connector-j-8.4.0.jar` como biblioteca e defina a classe principal acima.

### Pelo Eclipse

O projeto já contém `.project` e `.classpath`. Use **File > Import > Existing Projects into Workspace** e selecione a pasta.

## Primeiro uso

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
- O usuário `root` do MySQL é usado apenas para simplificar o ambiente acadêmico local. Em um ambiente real, use um usuário restrito com permissões somente sobre `dbPassGuardian`.
- Este é um projeto acadêmico. Ele não implementa recuperação de conta, compartilhamento, auditoria, bloqueio por tentativas ou proteção contra um atacante com acesso à máquina.

## Histórico

| Versão | Data | Mudança |
|---|---|---|
| 1.0.0 | 2026-12-06 | Reescrita mínima em Java puro: 10 classes, login e CRUD de credenciais com PBKDF2 e AES-GCM. |
| 0.2.0 | 2026-12-01 | Arquitetura completa com cofres, categorias, HIBP, Argon2id, KEK/DEK, interface de console e 99 testes. Tag `v0.2.0-arquitetura-completa`. |

## Licença

Consulte o arquivo [LICENSE](LICENSE).

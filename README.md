# PassGuardian

Gerenciador de senhas em **Java 21**, **MySQL 8** e **criptografia AES-GCM**, com interface **Swing** e **modo terminal**. Quando o MySQL não está disponível, o programa continua funcionando com um arquivo local chamado **`Senhas.txt`**.

A autenticação de usuários fica em outro repositório. Este módulo **não exibe tela de login**: ele abre diretamente no cofre usando uma sessão local configurável. A versão completa anterior (cofres, categorias, HIBP, Argon2id, KEK/DEK e 99 testes) continua no histórico do Git.

**Versão atual:** 1.4.0 — 2026-12-06

## Funcionalidades

- Verificar se o MySQL está disponível e se a versão é **8.0 ou superior** antes de abrir o cofre.
- Perguntar se o banco e as tabelas podem ser criados quando ainda não existem.
- Migrar automaticamente a tabela antiga `tbCredencial` para `tbSenha`, preservando os dados, após autorização.
- Usar o arquivo `Senhas.txt` como pseudo-tabela quando o MySQL não estiver disponível, for incompatível ou a criação for recusada.
- Abrir direto no cofre, sem tela de login.
- Usar uma sessão local configurável por variáveis de ambiente.
- Adicionar, listar, pesquisar, alterar e excluir senhas.
- Reajustar o `AUTO_INCREMENT` ao excluir, reutilizando o ID da senha removida quando ela era a de maior ID.
- Mostrar uma senha sob demanda.
- Copiar a senha revelada e limpar a área de transferência após 30 segundos.
- Interface Swing com busca instantânea, atalhos e menu de contexto.
- Manter o modo terminal original funcionando.
- Criptografar as senhas com AES-256-GCM nos dois modos de armazenamento.
- Guardar apenas o hash da senha local para validar o perfil.

## Tecnologias

| Item | Uso |
|---|---|
| Java | 21 |
| Banco | MySQL 8.0 ou superior |
| Alternativa | Arquivo local `Senhas.txt` |
| Persistência | JDBC puro com `PreparedStatement` ou repositório de arquivo |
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
    │   ├── Principal.java              # entrada do console
    │   └── PrincipalSwing.java         # entrada da interface gráfica
    ├── conexao/
    │   ├── Conexao.java
    │   └── InicializadorBanco.java
    ├── persistencia/InicializacaoPersistencia.java
    ├── modelo/
    │   ├── Usuario.java
    │   └── Senha.java
    ├── dao/
    │   ├── UsuarioRepositorio.java
    │   ├── SenhaRepositorio.java
    │   ├── UsuarioDAO.java
    │   ├── SenhaDAO.java
    │   └── arquivo/ArquivoSenhas.java
    ├── controle/
    │   ├── PassGuardianController.java
    │   └── SessaoLocal.java
    ├── seguranca/Criptografia.java
    ├── visao/PassGuardianView.java
    └── visao/swing/
        ├── EstiloSwing.java
        ├── DialogoSenha.java
        ├── DialogoMostrarSenha.java
        ├── PainelSenhas.java
        └── JanelaPrincipal.java
```

São 21 classes: 16 de núcleo/entrada e 5 da interface Swing.

## Armazenamento

O PassGuardian tenta primeiro o MySQL. O arquivo `Senhas.txt` é o modo alternativo.

### MySQL (preferencial)

Por padrão, a aplicação usa:

```text
Host:    127.0.0.1
Porta:   3307
Usuário: root
Senha:   (vazia)
Banco:   dbPassGuardian
```

Essas configurações ficam em `src/br/com/passwarriors/passguardian/conexao/Conexao.java`, nas constantes `HOST`, `PORTA`, `USUARIO` e `SENHA`.

Na abertura, o programa:

1. testa a conexão e confere se o servidor é MySQL 8.0 ou superior;
2. verifica se o banco `dbPassGuardian` existe;
3. pergunta se pode criar o banco e as tabelas `tbUsuario` e `tbSenha` quando falta algo;
4. se a tabela antiga `tbCredencial` existir, pergunta se pode renomeá-la para `tbSenha`, preservando os dados;
5. se o usuário recusar, passa para o modo `Senhas.txt`.

O sistema não remove bancos nem dados existentes; a migração apenas renomeia a tabela antiga, após autorização. A pergunta aparece no console ou em uma caixa de diálogo na interface Swing.

> Os IDs das senhas são gerados pelo `AUTO_INCREMENT` do MySQL. Ao excluir, o PassGuardian reajusta o contador para `MAX(id) + 1`: se a senha de maior ID for removida, a próxima inserção reutiliza esse ID; se a tabela ficar vazia, o próximo ID volta a ser 1. O ajuste exige permissão `ALTER` sobre `tbSenha`.

### `Senhas.txt` (alternativo)

Se o MySQL estiver indisponível, tiver versão incompatível ou a criação for recusada, o programa avisa:

> Para um bom funcionamento, será criado um arquivo chamado `Senhas.txt`, onde os dados serão guardados como uma pseudo-tabela.

O arquivo fica, por padrão, na pasta em que o programa foi executado. Para usar outro caminho, defina `PASSGUARDIAN_ARQUIVO`:

```bash
export PASSGUARDIAN_ARQUIVO="/caminho/seguro/Senhas.txt"
```

O arquivo tem um cabeçalho de versão e registros nos formatos:

```text
USUARIO|id|nome|email|senhaHash|saltAutenticacao|saltCriptografia
SENHA|id|usuarioId|servico|login|senhaCifrada|iv|observacoes
```

Os campos de texto são gravados em Base64 para não conflitar com o separador. As senhas continuam cifradas com AES-256-GCM; o arquivo guarda apenas o texto cifrado e o IV. A gravação é atômica e, em sistemas com POSIX, o arquivo recebe permissão `600`.

O arquivo é ignorado pelo Git por meio do `.gitignore`. Não o edite enquanto o programa estiver aberto. Para fazer backup, copie-o com o PassGuardian fechado.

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

Se o perfil ainda não existir no armazenamento escolhido, ele é criado automaticamente na primeira abertura. Se já existir, a senha configurada precisa corresponder ao hash salvo.

### Senha de demonstração

Na base demo local, o perfil `root` tem a senha `RogerAulaDePOO` no ID 1:

| Campo | Valor |
|---|---|
| Serviço | `RogerAulaDePOO` |
| Login | `roger` |
| Senha | `GitInitGitCommitGitPush` |
| Observações | `Senha de demonstração da aula de POO.` |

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
./build.sh
./run-swing.sh
```

Se quiser usar o MySQL isolado, inicie-o antes:

```bash
./scripts/mysql-isolado.sh start
```

Sem MySQL, a interface oferece o modo `Senhas.txt` automaticamente. Ela precisa de um ambiente gráfico (`DISPLAY`) e abre diretamente em **Minhas senhas**, sem passar por login.

### Pelo terminal

```bash
./build.sh
./run.sh
```

O terminal também abre direto no menu de senhas e usa o mesmo fallback para `Senhas.txt`.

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

O terminal embutido oferece um console real, então `System.console()` libera a leitura mascarada da senha dos registros. Ao executar a classe `Principal` diretamente no painel **Output**, a senha digitada fica visível.

> Se o NetBeans abrir uma versão antiga do projeto ou não reconhecer a pasta `nbproject`, feche o projeto e use **File > Open Project** novamente. Não é necessário importar como projeto Eclipse.

### Pelo Eclipse

O projeto já contém `.project` e `.classpath`. Use **File > Import > Existing Projects into Workspace** e selecione a pasta. Escolha `PrincipalSwing` ou `Principal` na configuração de execução, conforme a interface desejada.

## Primeiro uso

1. Abra a aplicação com `./run-swing.sh` ou pelo NetBeans.
2. Se o MySQL não estiver disponível, aceite o modo `Senhas.txt` ou inicie o banco isolado.
3. Clique em **Adicionar** e informe serviço, login e senha.
4. Use a busca para filtrar por serviço, login ou observação.
5. Selecione uma linha e use **Mostrar senha**, **Editar** ou **Excluir**.

Atalhos: `Ctrl+N` adiciona, `Ctrl+F` foca a busca, `F2` edita, `Enter` mostra a senha e `Delete` exclui.

No terminal, use o menu numérico para adicionar, listar, pesquisar, alterar, excluir ou mostrar senhas.

## Segurança

- A autenticação de usuários é responsabilidade do sistema externo; este módulo abre uma sessão local para acessar o cofre.
- A senha local não é armazenada. O armazenamento guarda um hash PBKDF2-HMAC-SHA256 com 210.000 iterações e salt aleatório.
- A chave AES-256 é derivada da senha local com um salt separado e existe apenas em memória durante a sessão.
- Cada senha usa AES-GCM com IV aleatório de 12 bytes e tag de 128 bits.
- No MySQL, as consultas de senhas sempre incluem o `usuario_id`, mantendo o vínculo com o perfil local.
- No modo `Senhas.txt`, o arquivo guarda os mesmos dados cifrados e recebe permissão restrita quando possível.
- Na interface Swing, as senhas aparecem mascaradas por padrão. O botão **Mostrar** é uma ação explícita.
- Ao copiar uma senha, a área de transferência é limpa após 30 segundos caso ainda contenha o valor copiado.
- O usuário `root` do MySQL é usado apenas para simplificar o ambiente acadêmico local. Em um ambiente real, use um usuário restrito com permissões somente sobre `dbPassGuardian`.
- Este é um projeto acadêmico. Ele não implementa recuperação de conta, compartilhamento, auditoria, bloqueio por tentativas ou proteção contra um atacante com acesso à máquina.

## Histórico

| Versão | Data | Mudança |
|---|---|---|
| 1.4.0 | 2026-12-06 | Verifica a versão do MySQL, pergunta antes de criar banco/tabelas, migra `tbCredencial` para `tbSenha` e adiciona o modo `Senhas.txt` com CRUD completo e criptografia. |
| 1.3.0 | 2026-12-06 | Reajusta o `AUTO_INCREMENT` ao excluir senhas, permitindo reutilizar o ID da última senha removida e voltar ao ID 1 quando a tabela fica vazia. |
| 1.2.1 | 2026-12-06 | Atualiza a senha demo para `RogerAulaDePOO`, com login `roger` e a senha `GitInitGitCommitGitPush`. |
| 1.2.0 | 2026-12-06 | Remove a tela de login e abre direto no cofre com sessão local configurável; exclui a pasta de testes vazia. |
| 1.1.0 | 2026-12-06 | Interface Swing completa com cadastro, CRUD, busca, revelação e cópia de senhas, preservando o modo terminal. |
| 1.0.2 | 2026-12-06 | Conta demo `root` / `toor`, senha `Whatsapp` no ID 1 e documentação do `AUTO_INCREMENT`. |
| 1.0.1 | 2026-12-06 | Suporte nativo ao Apache NetBeans com projeto Java SE/Ant, biblioteca e classe principal pré-configuradas. |
| 1.0.0 | 2026-12-06 | Reescrita mínima em Java puro: 10 classes, login e CRUD de senhas com PBKDF2 e AES-GCM. |
| 0.2.0 | 2026-12-01 | Arquitetura completa com cofres, categorias, HIBP, Argon2id, KEK/DEK, interface de console e 99 testes. Tag `v0.2.0-arquitetura-completa`. |

## Licença

Consulte o arquivo [LICENSE](LICENSE).

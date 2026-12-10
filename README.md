# PassGuardian

Gerenciador de senhas em **Java 8**, **MySQL 8** e **criptografia AES-GCM**, com interface **Swing** e **modo terminal**. Na abertura, o programa pergunta se você quer conectar ao MySQL. Se a conexão não for feita, ele continua funcionando com um arquivo local chamado **`Senhas.txt`**.

A autenticação de usuários fica em outro repositório. Este módulo **não exibe tela de login**: ele abre diretamente no cofre usando uma sessão local configurável. A interface Swing também consulta a API gratuita **Pwned Passwords** para avisar quando uma senha já apareceu em vazamentos públicos. A versão completa anterior (cofres, categorias, HIBP de e-mails, Argon2id, KEK/DEK e 99 testes) continua no histórico do Git.

**Versão atual:** 1.7.0 — 2026-12-09

## Funcionalidades

- Consultar a API Pwned Passwords para saber se uma senha já apareceu em vazamentos públicos.
- Substituir uma senha vazada por outra aleatória com o mesmo número de caracteres.
- Mostrar a nova senha após a substituição para que ela possa ser copiada e atualizada no serviço.
- Perguntar, na abertura, se o usuário deseja conectar ao MySQL.
- Verificar se o MySQL está disponível e se a versão é **8.0 ou superior** antes de abrir o cofre.
- Perguntar se o banco e as tabelas podem ser criados quando ainda não existem.
- Pedir um nome de usuário para o perfil local quando o modo `Senhas.txt` é usado e ainda não há perfil no arquivo.
- Migrar automaticamente a tabela antiga `tbCredencial` para `tbSenha`, preservando os dados, após autorização.
- Usar o arquivo `Senhas.txt` como pseudo-tabela quando o MySQL não estiver disponível, for incompatível ou a criação for recusada.
- Abrir direto no cofre, sem tela de login.
- Usar uma sessão local configurável por variáveis de ambiente.
- Adicionar, listar, pesquisar, alterar e excluir senhas.
- Reajustar o `AUTO_INCREMENT` ao excluir, reutilizando o ID da senha removida quando ela era a de maior ID.
- Mostrar uma senha sob demanda.
- Copiar a senha e limpar a área de transferência após 30 segundos.
- Interface Swing em layout mestre-detalhe, com a lista de senhas à esquerda, os detalhes da senha selecionada à direita, busca instantânea, atalhos e menu de contexto.
- Diálogos próprios e ícones vetoriais desenhados pela aplicação, sem dependências externas de tema.
- Manter o modo terminal original funcionando.
- Criptografar as senhas com AES-256-GCM nos dois modos de armazenamento.
- Guardar apenas o hash da senha local para validar o perfil.

## Tecnologias

| Item | Uso |
|---|---|
| Java | 8 (8u161 ou superior) |
| Banco | MySQL 8.0 ou superior |
| Alternativa | Arquivo local `Senhas.txt` |
| Persistência | JDBC puro com `PreparedStatement` ou repositório de arquivo |
| Criptografia | PBKDF2-HMAC-SHA256 + AES-256-GCM |
| Verificação de vazamentos | API Pwned Passwords (Have I Been Pwned), gratuita, com k-anonymity |
| Autenticação | Externa, em outro repositório; este módulo usa sessão local |
| Interface | Swing (Nimbus) e terminal |
| Build | `javac` + scripts `build.sh`, `test.sh`, `run.sh` e `run-swing.sh`; projeto Java SE com Ant no NetBeans |
| Testes | `./test.sh` (teste de fumaça sem dependências externas) |

Sem Maven, Spring, Hibernate ou JPA. A interface gráfica usa apenas a biblioteca padrão do JDK.

O código-fonte usa apenas recursos e APIs do Java 8. Quando o JDK instalado é mais novo, o `build.sh` compila com `--release 8` para garantir compatibilidade; com o próprio JDK 8, usa `-source 1.8 -target 1.8`. O Java 8u161 ou superior já traz as políticas de força ilimitada necessárias para o AES-256.

## Estrutura

```text
03-PassGuardian/
├── .classpath
├── .project
├── build.sh
├── test.sh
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
├── test/br/com/passwarriors/passguardian/
│   └── TesteFumaca.java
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
    │   ├── PerfilLocal.java
    │   └── SessaoLocal.java
    ├── seguranca/
    │   ├── Criptografia.java
    │   └── VerificadorVazamentos.java
    ├── visao/PassGuardianView.java
    └── visao/swing/
        ├── EstiloSwing.java
        ├── Icones.java
        ├── DialogoMensagem.java
        ├── DialogoEntrada.java
        ├── DialogoSenha.java
        ├── DialogoMostrarSenha.java
        ├── DialogoVazamento.java
        ├── PainelSenhas.java
        └── JanelaPrincipal.java
```

São 27 classes: 18 de núcleo/entrada e 9 da interface Swing.

## Armazenamento

O PassGuardian pergunta primeiro se deve conectar ao MySQL. Se a resposta for sim, ele tenta o banco; se for não, ou se a conexão falhar, usa o arquivo `Senhas.txt`.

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

1. pergunta se o usuário deseja conectar ao MySQL;
2. se a resposta for sim, testa a conexão e confere se o servidor é MySQL 8.0 ou superior;
3. verifica se o banco `dbPassGuardian` existe;
4. pergunta se pode criar o banco e as tabelas `tbUsuario` e `tbSenha` quando falta algo;
5. se a tabela antiga `tbCredencial` existir, pergunta se pode renomeá-la para `tbSenha`, preservando os dados;
6. se o usuário recusar a conexão ou a criação, passa para o modo `Senhas.txt`.

O sistema não remove bancos nem dados existentes; a migração apenas renomeia a tabela antiga, após autorização. A pergunta aparece no console ou em uma caixa de diálogo na interface Swing.

> Os IDs das senhas são gerados pelo `AUTO_INCREMENT` do MySQL. Ao excluir, o PassGuardian reajusta o contador para `MAX(id) + 1`: se a senha de maior ID for removida, a próxima inserção reutiliza esse ID; se a tabela ficar vazia, o próximo ID volta a ser 1. O ajuste exige permissão `ALTER` sobre `tbSenha`.

### `Senhas.txt` (alternativo)

Se o MySQL estiver indisponível, tiver versão incompatível ou a conexão/criação for recusada, o programa avisa:

> Para um bom funcionamento, será criado um arquivo chamado `Senhas.txt`, onde os dados serão guardados como uma pseudo-tabela.

Quando o arquivo ainda não tem nenhum perfil, a abertura também pede um **nome de usuário local**. Esse nome identifica o perfil no arquivo e aparece na interface. Nas próximas aberturas, o perfil existente é reaproveitado automaticamente, sem pedir o nome de novo.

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

Se o perfil ainda não existir no armazenamento escolhido, ele é criado na primeira abertura. No MySQL, vale o perfil configurado pelas variáveis de ambiente. No modo `Senhas.txt`, quando o arquivo é novo, o programa pede um nome de usuário: ele se torna o e-mail e o nome exibido do perfil local. A senha continua sendo `PASSGUARDIAN_SENHA` (ou `toor` por padrão). Se o perfil já existir, a senha configurada precisa corresponder ao hash salvo.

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

Sem MySQL, ou se você recusar a conexão na pergunta inicial, a interface oferece o modo `Senhas.txt`. Na primeira vez, ela pede um nome de usuário para o perfil local. A interface precisa de um ambiente gráfico (`DISPLAY`) e abre diretamente em **Minhas senhas**, sem passar por login.

### Pelo terminal

```bash
./build.sh
./run.sh
```

O terminal também pergunta se deve conectar ao MySQL, pede o nome de usuário local quando necessário e abre direto no menu de senhas.

### Testes

```bash
./test.sh
```

O script compila o projeto e executa os testes de fumaça de criptografia, persistência em `Senhas.txt` e inicialização no modo arquivo. Os testes não usam JUnit nem dependências externas e também rodam com Java 8.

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
2. Responda se deseja conectar ao MySQL. Se recusar ou não houver conexão, escolha o nome de usuário do cofre local e use o modo `Senhas.txt`.
3. Clique em **Nova senha** e informe serviço, login e senha. O formulário também gera uma senha forte quando necessário.
4. Use a busca para filtrar por serviço, login ou observação.
5. Selecione uma senha na lista: os detalhes aparecem à direita, com botões para copiar o login, mostrar ou copiar a senha, editar, verificar vazamento e excluir.
6. Se a verificação encontrar a senha em vazamentos, escolha **Substituir senha**. A nova senha será exibida para você copiar e atualizar no serviço.

Atalhos: `Ctrl+N` adiciona, `Ctrl+F` foca a busca, `F2` edita, `Enter` mostra ou oculta a senha, `Delete` exclui, as setas `↑`/`↓` navegam pela lista e `Esc` limpa a busca. O menu de contexto (clique direito) também oferece **Verificar vazamento**.

No terminal, use o menu numérico para adicionar, listar, pesquisar, alterar, excluir ou mostrar senhas.

## Verificação de vazamentos

Na interface Swing, selecione uma senha e clique em **Verificar vazamento**. O programa pergunta se você quer consultar a base pública **Pwned Passwords**. Se você confirmar:

- quando a senha aparece na base, o programa mostra um alerta vermelho, o número de ocorrências e pergunta se deseja substituir;
- quando você aceita substituir, ele gera uma nova senha aleatória com a **mesma quantidade de caracteres**, guarda a versão cifrada e exibe a nova senha uma única vez para cópia;
- quando a senha não aparece, mostra uma confirmação verde e a mensagem **“Não detectamos vazamentos atrelados a esta senha.”**

A consulta usa **k-anonymity**: o PassGuardian calcula o SHA-1 da senha localmente e envia somente os 5 primeiros caracteres do hash para `https://api.pwnedpasswords.com/range/...`. A senha completa não sai do computador. O cabeçalho `Add-Padding` também é enviado para que o tamanho da resposta não revele qual prefixo foi consultado.

O número retornado é a quantidade de vezes que a senha apareceu na base pública, não a quantidade de empresas distintas. A API é gratuita e não exige chave. A verificação precisa de internet; se a consulta falhar, o programa mostra o erro e a senha permanece inalterada.

A nova senha é gerada com `SecureRandom`. Para tamanhos de quatro caracteres ou mais, ela contém pelo menos uma letra maiúscula, uma minúscula, um dígito e um símbolo.

## Segurança

- A autenticação de usuários é responsabilidade do sistema externo; este módulo abre uma sessão local para acessar o cofre.
- O nome de usuário escolhido no modo `Senhas.txt` identifica o perfil, mas não é uma autenticação: a proteção continua sendo a senha local.
- A senha local não é armazenada. O armazenamento guarda um hash PBKDF2-HMAC-SHA256 com 210.000 iterações e salt aleatório.
- A chave AES-256 é derivada da senha local com um salt separado e existe apenas em memória durante a sessão.
- Cada senha usa AES-GCM com IV aleatório de 12 bytes e tag de 128 bits.
- No MySQL, as consultas de senhas sempre incluem o `usuario_id`, mantendo o vínculo com o perfil local.
- No modo `Senhas.txt`, o arquivo guarda os mesmos dados cifrados e recebe permissão restrita quando possível.
- Na interface Swing, as senhas aparecem mascaradas por padrão. O ícone de olho revela a senha por 20 segundos e depois a oculta novamente.
- A verificação de vazamento não envia a senha: somente os 5 primeiros caracteres do SHA-1 são consultados, com k-anonymity e padding na resposta.
- A substituição usa `SecureRandom` e mantém o tamanho original. A nova senha é exibida uma vez e guardada apenas na forma cifrada.
- Ao copiar uma senha, a área de transferência é limpa após 30 segundos caso ainda contenha o valor copiado.
- O usuário `root` do MySQL é usado apenas para simplificar o ambiente acadêmico local. Em um ambiente real, use um usuário restrito com permissões somente sobre `dbPassGuardian`.
- Este é um projeto acadêmico. Ele não implementa recuperação de conta, compartilhamento, auditoria, bloqueio por tentativas ou proteção contra um atacante com acesso à máquina.

## Histórico

| Versão | Data | Mudança |
|---|---|---|
| 1.7.0 | 2026-12-09 | Redesenha a interface Swing em layout mestre-detalhe, com busca instantânea, diálogos próprios, ícones vetoriais e ações junto da senha selecionada. |
| 1.6.0 | 2026-12-08 | Adiciona a verificação de vazamentos pela API Pwned Passwords, com k-anonymity, aviso visual e substituição por uma senha aleatória de mesmo tamanho. |
| 1.5.0 | 2026-12-08 | Pergunta na abertura se o usuário quer conectar ao MySQL e, no modo `Senhas.txt`, permite escolher o nome de usuário do perfil local quando ainda não existe perfil. |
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

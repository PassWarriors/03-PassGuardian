# Diagrama de classes — PASSGUARDIAN

**Versão:** 1.2 — modelo de domínio e camadas implementadas.

---

## 1. Modelo de domínio

```mermaid
classDiagram
    class Usuario {
        -Long id
        -String nome
        -String email
        -String senhaHash
        -String chaveRecuperacaoHash
        -LocalDateTime criadoEm
        +Usuario()
        +Usuario(nome, email, senhaHash, chaveRecuperacaoHash)
        +Usuario(id, nome, email, senhaHash, chaveRecuperacaoHash, criadoEm)
        +getId() Long
        +setId(Long)
        +getNome() String
        +setNome(String)
        +getEmail() String
        +setEmail(String)
        +getSenhaHash() String
        +setSenhaHash(String)
        +getChaveRecuperacaoHash() String
        +setChaveRecuperacaoHash(String)
        +getCriadoEm() LocalDateTime
        +setCriadoEm(LocalDateTime)
    }

    class Cofre {
        -Long id
        -Usuario usuario
        -String nome
        -LocalDateTime criadoEm
        +Cofre()
        +Cofre(usuario, nome)
        +Cofre(id, usuario, nome, criadoEm)
        +getId() Long
        +setId(Long)
        +getUsuario() Usuario
        +setUsuario(Usuario)
        +getNome() String
        +setNome(String)
        +getCriadoEm() LocalDateTime
        +setCriadoEm(LocalDateTime)
    }

    class Categoria {
        -Long id
        -Usuario usuario
        -String nome
        +Categoria()
        +Categoria(usuario, nome)
        +Categoria(id, usuario, nome)
        +getId() Long
        +setId(Long)
        +getUsuario() Usuario
        +setUsuario(Usuario)
        +getNome() String
        +setNome(String)
    }

    class Credencial {
        -Long id
        -String titulo
        -String login
        -byte[] senhaCifrada
        -byte[] nonce
        -String url
        -String observacoes
        -Cofre cofre
        -Categoria categoria
        -Integer forca
        -String nivelForca
        -LocalDateTime criadoEm
        -LocalDateTime atualizadoEm
        +Credencial()
        +Credencial(titulo, login, senhaCifrada, nonce, cofre, categoria)
        +getId() Long
        +setId(Long)
        +getTitulo() String
        +setTitulo(String)
        +getLogin() String
        +setLogin(String)
        +getSenhaCifrada() byte[]
        +setSenhaCifrada(byte[])
        +getNonce() byte[]
        +setNonce(byte[])
        +getUrl() String
        +setUrl(String)
        +getObservacoes() String
        +setObservacoes(String)
        +getCofre() Cofre
        +setCofre(Cofre)
        +getCategoria() Categoria
        +setCategoria(Categoria)
        +getForca() Integer
        +setForca(Integer)
        +getNivelForca() String
        +setNivelForca(String)
        +getCriadoEm() LocalDateTime
        +setCriadoEm(LocalDateTime)
        +getAtualizadoEm() LocalDateTime
        +setAtualizadoEm(LocalDateTime)
    }

    Usuario "1" --> "0..*" Cofre : possui
    Usuario "1" --> "0..*" Categoria : possui
    Cofre "1" --> "0..*" Credencial : contém
    Categoria "0..1" --> "0..*" Credencial : classifica
```

### Decisões do modelo

- As associações são unidirecionais dos filhos para os pais (`Cofre → Usuario`, `Categoria → Usuario`, `Credencial → Cofre`, `Credencial → Categoria`).
- `Usuario` não mantém listas de cofres ou categorias; as listas são resultados de consultas dos DAOs.
- `Credencial` não mantém referência direta ao `Usuario`; o proprietário é obtido por `cofre.getUsuario()`.
- `Categoria` é opcional em `Credencial` (`0..1`).
- `senhaCifrada` e `nonce` são `byte[]`; getters e setters farão cópia defensiva.

---

## 2. Camadas implementadas

```text
PassGuardianApplication
 ├── config/DatabaseConfig
 ├── database/DatabaseConnection
 ├── dao/UsuarioDAO, CofreDAO, CategoriaDAO, CredencialDAO, ChaveUsuarioDAO
 ├── security/hashing/PasswordHasher, security/crypto/AesGcmCipher,
 │   security/crypto/GerenciadorChaves
 ├── security/password/AnalisadorSenha, GeradorSenha, AnaliseSenha,
 │   ClassificacaoSenha, OpcoesGeracaoSenha, SenhaGerada
 ├── integration/hibp/HibpClient
 ├── service/AutenticacaoService, CofreService, CategoriaService,
 │   CredencialService, FerramentasSenhaService, SessaoUsuario
 ├── controller/AutenticacaoController, CofreController,
 │   CategoriaController, CredencialController,
 │   FerramentasSenhaController
 ├── util/CredencialFiltro
 └── ui/console/PassGuardianConsole, Terminal, EntradaConsole,
     ConsoleView, MenuPrincipalConsole, MenuCredenciaisConsole,
     FormularioCredencialConsole, GeradorSenhaConsole,
     MenuFerramentasConsole, MenuContaConsole, MenuCofresConsole,
     MenuCategoriasConsole
```

`ChaveUsuarioDAO` persiste `RegistroChaveUsuario` em `chaves_usuario`. Esse registro é um DTO de persistência, não um Model de domínio. A DEK é transportada em memória por `SessaoUsuario` e nunca é exposta pela UI.

O diagrama de domínio acima não inclui as classes de infraestrutura; ele representa apenas as quatro entidades e seus relacionamentos.

# DER — PASSGUARDIAN

**Banco:** `passguardian`  
**SGBD:** MySQL 8.0+  
**Engine:** InnoDB  
**Charset/Collation:** `utf8mb4` / `utf8mb4_unicode_ci`  
**Versão:** 1.1 — modelo com material de chave KEK/DEK

---

## 1. Convenções

- Tabelas e colunas em português, `snake_case`.
- Classes e atributos Java em português, `camelCase`.
- Chaves primárias `BIGINT AUTO_INCREMENT`, mapeadas para `Long`.
- Datas `DATETIME`, mapeadas para `LocalDateTime`.
- Dados binários `BLOB`/`VARBINARY`, mapeados para `byte[]`.
- Chaves estrangeiras com `ON DELETE RESTRICT` e `ON UPDATE CASCADE`.
- Não há exclusões em cascata.
- O schema não usa `DROP` e pode ser aplicado com `CREATE ... IF NOT EXISTS`.

---

## 2. Visão geral

```text
usuarios 1 ─── N cofres
usuarios 1 ─── N categorias
usuarios 1 ─── 0..1 chaves_usuario
cofres    1 ─── N credenciais
categorias 1 ─── N credenciais   (categoria opcional na credencial)
```

Uma credencial pertence obrigatoriamente a um cofre.  
Uma credencial pode não ter categoria.  
Uma categoria pertence a um usuário e pode organizar credenciais de cofres diferentes desse mesmo usuário.

---

## 3. Tabelas

### 3.1 `usuarios`

| Coluna | Tipo | Nulo | Default | Restrição |
|---|---|---|---|---|
| `id` | `BIGINT` | não | `AUTO_INCREMENT` | PK |
| `nome` | `VARCHAR(120)` | não | — | — |
| `email` | `VARCHAR(254)` | não | — | UNIQUE |
| `senha_hash` | `VARCHAR(255)` | não | — | Hash de autenticação; nunca senha em claro |
| `chave_recuperacao_hash` | `VARCHAR(255)` | sim | `NULL` | Hash do material de recuperação |
| `criado_em` | `DATETIME` | não | `CURRENT_TIMESTAMP` | — |

Índices:

- `PRIMARY KEY (id)`
- `UNIQUE KEY uk_usuarios_email (email)`

---

### 3.2 `cofres`

| Coluna | Tipo | Nulo | Default | Restrição |
|---|---|---|---|---|
| `id` | `BIGINT` | não | `AUTO_INCREMENT` | PK |
| `usuario_id` | `BIGINT` | não | — | FK → `usuarios.id` |
| `nome` | `VARCHAR(120)` | não | — | — |
| `criado_em` | `DATETIME` | não | `CURRENT_TIMESTAMP` | — |

Índices e restrições:

- `PRIMARY KEY (id)`
- `UNIQUE KEY uk_cofres_id_usuario (id, usuario_id)` — necessário para a FK composta de `credenciais`
- `KEY idx_cofres_usuario (usuario_id)`
- `CONSTRAINT fk_cofres_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id)`

---

### 3.3 `categorias`

| Coluna | Tipo | Nulo | Default | Restrição |
|---|---|---|---|---|
| `id` | `BIGINT` | não | `AUTO_INCREMENT` | PK |
| `usuario_id` | `BIGINT` | não | — | FK → `usuarios.id` |
| `nome` | `VARCHAR(80)` | não | — | — |

Índices e restrições:

- `PRIMARY KEY (id)`
- `UNIQUE KEY uk_categorias_usuario_nome (usuario_id, nome)` — impede duplicidade por usuário
- `UNIQUE KEY uk_categorias_id_usuario (id, usuario_id)` — necessário para a FK composta de `credenciais`
- `CONSTRAINT fk_categorias_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id)`

O índice único `(usuario_id, nome)` também atende à FK de `usuario_id`.

---

### 3.4 `credenciais`

| Coluna | Tipo | Nulo | Default | Restrição |
|---|---|---|---|---|
| `id` | `BIGINT` | não | `AUTO_INCREMENT` | PK |
| `usuario_id` | `BIGINT` | não | — | FK → `usuarios.id`; coluna de integridade |
| `cofre_id` | `BIGINT` | não | — | FK composta → `cofres(id, usuario_id)` |
| `categoria_id` | `BIGINT` | sim | `NULL` | FK composta → `categorias(id, usuario_id)` |
| `titulo` | `VARCHAR(120)` | não | — | — |
| `login` | `VARCHAR(255)` | não | — | — |
| `senha_cifrada` | `BLOB` | não | — | Texto cifrado AES-GCM + tag de 128 bits |
| `nonce` | `VARBINARY(12)` | não | — | Nonce GCM; `CHECK (OCTET_LENGTH(nonce) = 12)` |
| `url` | `VARCHAR(2048)` | sim | `NULL` | — |
| `observacoes` | `TEXT` | sim | `NULL` | — |
| `forca` | `INT` | sim | `NULL` | Pontuação heurística de 0 a 100 |
| `nivel_forca` | `VARCHAR(40)` | sim | `NULL` | Classificação: Fraca, Intermediária ou Forte |
| `criado_em` | `DATETIME` | não | `CURRENT_TIMESTAMP` | — |
| `atualizado_em` | `DATETIME` | não | `CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP` | — |

Índices e restrições:

- `PRIMARY KEY (id)`
- `KEY idx_credenciais_usuario (usuario_id)`
- `KEY idx_credenciais_cofre (cofre_id, usuario_id)`
- `KEY idx_credenciais_categoria (categoria_id, usuario_id)`
- `CONSTRAINT fk_credenciais_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id)`
- `CONSTRAINT fk_credenciais_cofre_usuario FOREIGN KEY (cofre_id, usuario_id) REFERENCES cofres (id, usuario_id)`
- `CONSTRAINT fk_credenciais_categoria_usuario FOREIGN KEY (categoria_id, usuario_id) REFERENCES categorias (id, usuario_id)`
- `CONSTRAINT chk_credenciais_nonce_gcm CHECK (OCTET_LENGTH(nonce) = 12)`

---

### 3.5 `chaves_usuario`

Material de chave por usuário (hierarquia KEK/DEK). Não armazena senha mestra, KEK ou DEK em claro.

| Coluna | Tipo | Nulo | Default | Restrição |
|---|---|---|---|---|
| `usuario_id` | `BIGINT` | não | — | PK; FK → `usuarios.id` |
| `versao` | `INT` | não | `1` | Versão do formato |
| `kdf_salt` | `VARBINARY(32)` | não | — | Salt Argon2id; `CHECK (OCTET_LENGTH(kdf_salt) >= 16)` |
| `kdf_memoria_kb` | `INT` | não | — | Custo de memória; `CHECK > 0` |
| `kdf_iteracoes` | `INT` | não | — | Iterações; `CHECK > 0` |
| `kdf_paralelismo` | `INT` | não | — | Paralelismo; `CHECK > 0` |
| `dek_cifrada` | `VARBINARY(128)` | não | — | DEK encapsulada por AES-GCM |
| `dek_nonce` | `VARBINARY(12)` | não | — | Nonce GCM; `CHECK (OCTET_LENGTH(dek_nonce) = 12)` |
| `criado_em` | `DATETIME` | não | `CURRENT_TIMESTAMP` | — |
| `atualizado_em` | `DATETIME` | não | `CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP` | — |

Índices e restrições:

- `PRIMARY KEY (usuario_id)`
- `CONSTRAINT fk_chaves_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE RESTRICT ON UPDATE CASCADE`
- `CONSTRAINT chk_chaves_salt CHECK (OCTET_LENGTH(kdf_salt) >= 16)`
- `CONSTRAINT chk_chaves_parametros CHECK (kdf_memoria_kb > 0 AND kdf_iteracoes > 0 AND kdf_paralelismo > 0)`
- `CONSTRAINT chk_chaves_nonce CHECK (OCTET_LENGTH(dek_nonce) = 12)`

Relação: `usuarios 1 ─── 0..1 chaves_usuario`.

---

## 4. Integridade de propriedade

A coluna `credenciais.usuario_id` é uma **coluna de integridade**, não um atributo do Model `Credencial`.

Ela existe para permitir as FKs compostas:

```text
(credenciais.cofre_id, credenciais.usuario_id)
    → (cofres.id, cofres.usuario_id)

(credenciais.categoria_id, credenciais.usuario_id)
    → (categorias.id, categorias.usuario_id)
```

Com isso, o banco garante que:

- o cofre pertence ao mesmo usuário da credencial;
- a categoria, quando informada, pertence ao mesmo usuário da credencial.

Quando `categoria_id` é `NULL`, a FK composta de categoria não é verificada, permitindo credenciais sem categoria.

O DAO de credenciais deve preencher `usuario_id` a partir do proprietário do cofre. O Model não expõe esse campo.

---

## 5. Regras de exclusão

Todas as FKs usam `ON DELETE RESTRICT`:

- Excluir um usuário com cofres, categorias ou credenciais é bloqueado.
- Excluir um cofre com credenciais é bloqueado.
- Excluir uma categoria com credenciais é bloqueado.

A camada Service deve tratar esses casos explicitamente, seja bloqueando a operação com mensagem de negócio, seja desvinculando credenciais antes da exclusão. Não usar `ON DELETE CASCADE`.

---

## 6. Mapeamento Java ↔ SQL

| Java | SQL |
|---|---|
| `Usuario.id` | `usuarios.id` |
| `Usuario.nome` | `usuarios.nome` |
| `Usuario.email` | `usuarios.email` |
| `Usuario.senhaHash` | `usuarios.senha_hash` |
| `Usuario.chaveRecuperacaoHash` | `usuarios.chave_recuperacao_hash` |
| `Usuario.criadoEm` | `usuarios.criado_em` |
| `Cofre.id` | `cofres.id` |
| `Cofre.usuario` | `cofres.usuario_id` |
| `Cofre.nome` | `cofres.nome` |
| `Cofre.criadoEm` | `cofres.criado_em` |
| `Categoria.id` | `categorias.id` |
| `Categoria.usuario` | `categorias.usuario_id` |
| `Categoria.nome` | `categorias.nome` |
| `Credencial.id` | `credenciais.id` |
| `Credencial.titulo` | `credenciais.titulo` |
| `Credencial.login` | `credenciais.login` |
| `Credencial.senhaCifrada` | `credenciais.senha_cifrada` |
| `Credencial.nonce` | `credenciais.nonce` |
| `Credencial.url` | `credenciais.url` |
| `Credencial.observacoes` | `credenciais.observacoes` |
| `Credencial.cofre` | `credenciais.cofre_id` |
| `Credencial.categoria` | `credenciais.categoria_id` |
| `Credencial.forca` | `credenciais.forca` |
| `Credencial.nivelForca` | `credenciais.nivel_forca` |
| `Credencial.criadoEm` | `credenciais.criado_em` |
| `Credencial.atualizadoEm` | `credenciais.atualizado_em` |
| `RegistroChaveUsuario.usuarioId` | `chaves_usuario.usuario_id` |
| `RegistroChaveUsuario.versao` | `chaves_usuario.versao` |
| `RegistroChaveUsuario.kdfSalt` | `chaves_usuario.kdf_salt` |
| `RegistroChaveUsuario.kdfMemoriaKb` | `chaves_usuario.kdf_memoria_kb` |
| `RegistroChaveUsuario.kdfIteracoes` | `chaves_usuario.kdf_iteracoes` |
| `RegistroChaveUsuario.kdfParalelismo` | `chaves_usuario.kdf_paralelismo` |
| `RegistroChaveUsuario.dekCifrada` | `chaves_usuario.dek_cifrada` |
| `RegistroChaveUsuario.dekNonce` | `chaves_usuario.dek_nonce` |

`RegistroChaveUsuario` é um registro de persistência do DAO; não é um Model de domínio.

---

## 7. Gerenciamento de chaves

O material de chave fica em `chaves_usuario` e segue a hierarquia KEK/DEK:

```text
senha mestra → Argon2id(salt, m=65536, t=3, p=2) → KEK
KEK → AES-GCM → DEK encapsulada em chaves_usuario
DEK → AES-GCM → credenciais.senha_cifrada
```

Regras:

- `usuarios.senha_hash` é exclusivo para autenticação; **nunca** é usado como chave AES.
- A senha mestra, a KEK e a DEK em claro nunca são persistidas.
- A DEK é desembrulhada apenas em memória, após autenticação.
- Trocar a senha mestra gera novo salt e reencapsula a DEK; as credenciais não são recifradas.
- Excluir um usuário com material de chave é bloqueado pela FK (`ON DELETE RESTRICT`).

---

## 8. Observações

- `forca` e `nivel_forca` são preenchidos pelo Service no cadastro da credencial e sempre que a senha é alterada, usando a análise heurística de 0 a 100.
- `senha_cifrada` armazena o resultado do AES-GCM (texto cifrado + tag de 128 bits). O nonce é armazenado separadamente em `nonce`.
- Datas são gravadas em UTC pela aplicação e lidas como `LocalDateTime`.
- O banco não usa o usuário `root` para a aplicação.

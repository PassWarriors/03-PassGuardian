# Modelo entidade-relacionamento — PASSGUARDIAN

**Banco:** `passguardian`  
**SGBD:** MySQL 8.0+ / InnoDB / utf8mb4

---

## 1. Diagrama ER

```mermaid
erDiagram
    USUARIOS {
        BIGINT id PK
        VARCHAR nome
        VARCHAR email UK
        VARCHAR senha_hash
        VARCHAR chave_recuperacao_hash
        DATETIME criado_em
    }

    COFRES {
        BIGINT id PK
        BIGINT usuario_id FK
        VARCHAR nome
        DATETIME criado_em
    }

    CATEGORIAS {
        BIGINT id PK
        BIGINT usuario_id FK
        VARCHAR nome
    }

    CREDENCIAIS {
        BIGINT id PK
        BIGINT usuario_id FK
        BIGINT cofre_id FK
        BIGINT categoria_id FK
        VARCHAR titulo
        VARCHAR login
        BLOB senha_cifrada
        VARBINARY nonce
        VARCHAR url
        TEXT observacoes
        INT forca
        VARCHAR nivel_forca
        DATETIME criado_em
        DATETIME atualizado_em
    }

    CHAVES_USUARIO {
        BIGINT usuario_id PK
        INT versao
        VARBINARY kdf_salt
        INT kdf_memoria_kb
        INT kdf_iteracoes
        INT kdf_paralelismo
        VARBINARY dek_cifrada
        VARBINARY dek_nonce
        DATETIME criado_em
        DATETIME atualizado_em
    }

    USUARIOS ||--o{ COFRES : possui
    USUARIOS ||--o{ CATEGORIAS : possui
    USUARIOS ||--o| CHAVES_USUARIO : protege
    COFRES ||--o{ CREDENCIAIS : contem
    CATEGORIAS o|--o{ CREDENCIAIS : classifica
```

---

## 2. Cardinalidades

| Relação | Cardinalidade | Regra |
|---|---|---|
| `usuarios` → `cofres` | 1 : N | Cada cofre pertence a exatamente um usuário. |
| `usuarios` → `categorias` | 1 : N | Cada categoria pertence a exatamente um usuário. |
| `usuarios` → `chaves_usuario` | 1 : 0..1 | Cada usuário tem no máximo um registro de material de chave. |
| `cofres` → `credenciais` | 1 : N | Cada credencial pertence a exatamente um cofre. |
| `categorias` → `credenciais` | 0..1 : N | Cada credencial pode ter zero ou uma categoria. |

---

## 3. Chaves e restrições

### `usuarios`

- PK: `id`
- UK: `email`

### `cofres`

- PK: `id`
- FK: `usuario_id` → `usuarios.id`
- UK composta: `(id, usuario_id)` — necessária para a FK composta de `credenciais`

### `categorias`

- PK: `id`
- FK: `usuario_id` → `usuarios.id`
- UK: `(usuario_id, nome)` — impede nomes duplicados por usuário
- UK composta: `(id, usuario_id)` — necessária para a FK composta de `credenciais`

### `credenciais`

- PK: `id`
- FK: `usuario_id` → `usuarios.id`
- FK composta: `(cofre_id, usuario_id)` → `cofres(id, usuario_id)`
- FK composta: `(categoria_id, usuario_id)` → `categorias(id, usuario_id)`
- `categoria_id` aceita `NULL`
- `CHECK`: `OCTET_LENGTH(nonce) = 12`

### `chaves_usuario`

- PK: `usuario_id`
- FK: `usuario_id` → `usuarios.id` (`ON DELETE RESTRICT`)
- `CHECK`: `OCTET_LENGTH(kdf_salt) >= 16`
- `CHECK`: parâmetros de KDF maiores que zero
- `CHECK`: `OCTET_LENGTH(dek_nonce) = 12`

---

## 4. Integridade entre proprietários

A coluna `credenciais.usuario_id` existe para que o banco valide, por FKs compostas, que:

- o cofre da credencial pertence ao mesmo usuário da credencial;
- a categoria da credencial, quando informada, pertence ao mesmo usuário.

Ela não é um atributo do Model `Credencial`; é preenchida pelo DAO a partir do proprietário do cofre.

---

## 5. Política de exclusão

Todas as FKs usam `ON DELETE RESTRICT`:

- usuário com cofres/categorias/credenciais não pode ser excluído;
- cofre com credenciais não pode ser excluído;
- categoria com credenciais não pode ser excluída.

A camada Service deve tratar esses casos e nunca usar `ON DELETE CASCADE`.

---

## 6. Observações

- `senha_hash` é exclusivo para autenticação.
- `senha_cifrada` e `nonce` são os dados criptográficos da credencial.
- `chaves_usuario` guarda o salt/parâmetros do Argon2id e a DEK encapsulada; nunca guarda a senha mestra, a KEK ou a DEK em claro.
- A estratégia KEK/DEK está detalhada em `docs/security/security-architecture.md`.
- `forca` e `nivel_forca` são preenchidos na criação da credencial e quando a senha é alterada.

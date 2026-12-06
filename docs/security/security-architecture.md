# Arquitetura de segurança — PASSGUARDIAN

**Status:** implementada e coberta por testes automatizados.  
**Regra central:** hashing de autenticação e criptografia de credenciais são mecanismos diferentes e não podem ser confundidos.

---

## 1. Hashing de autenticação

Objetivo: armazenar uma prova verificável da senha de autenticação sem permitir recuperar a senha original.

- Algoritmo: **Argon2id** (BouncyCastle `Argon2BytesGenerator`).
- Salt individual e aleatório de 16 bytes por usuário.
- Parâmetros de custo: `m=65536` (64 MiB), `t=3`, `p=2`.
- Derivação de 32 bytes.
- Comparação com `MessageDigest.isEqual` (tempo constante).
- Armazenamento apenas do material derivado em `usuarios.senha_hash`.
- Nunca usar SHA-1, MD5 ou hash rápido para autenticação.

Formato armazenado:

```text
argon2id$v=19$m=65536,t=3,p=2$<salt-base64>$<hash-base64>
```

Implementação: `security/hashing/PasswordHasher` sobre `security/Argon2id`.

### Regra importante

`usuarios.senha_hash` **não** é chave AES e **não** é reutilizado para criptografar credenciais.

---

## 2. Criptografia de credenciais

Objetivo: permitir recuperar a senha armazenada somente por meio de uma operação autorizada de descriptografia.

- Algoritmo: **AES-GCM** (`AES/GCM/NoPadding`).
- Tamanho da chave: 256 bits.
- Nonce: 12 bytes, aleatório e único por operação com a mesma chave.
- Tag de autenticação: 128 bits.
- `credenciais.senha_cifrada`: texto cifrado + tag.
- `credenciais.nonce`: nonce separado, `VARBINARY(12)` com `CHECK` de tamanho.
- Falha de autenticação do GCM é convertida em `CriptografiaException`, nunca ignorada.
- O texto claro existe apenas em memória durante a operação autorizada.

Implementação: `security/crypto/AesGcmCipher` e `security/crypto/TextoCifrado`.

---

## 3. Estratégia de chaves (KEK/DEK)

### 3.1 Hierarquia

```text
senha mestra do usuário
        │
        ▼
Argon2id + salt (m=65536, t=3, p=2)
        │
        ▼
chave de encapsulamento (KEK, 256 bits)
        │
        ▼
AES-GCM desembrulha a chave de dados (DEK, 256 bits)
        │
        ▼
AES-GCM cifra/decifra as credenciais
```

A KEK é derivada da senha mestra com o salt e os parâmetros gravados em `chaves_usuario`. A DEK é gerada aleatoriamente no cadastro e permanece encapsulada no banco.

### 3.2 Armazenamento — `chaves_usuario`

| Coluna | Conteúdo |
|---|---|
| `usuario_id` | PK e FK para `usuarios.id` |
| `versao` | Versão do formato (atualmente `1`) |
| `kdf_salt` | Salt do Argon2id (`VARBINARY(32)`, mínimo 16 bytes) |
| `kdf_memoria_kb` | Custo de memória em KiB |
| `kdf_iteracoes` | Número de iterações |
| `kdf_paralelismo` | Grau de paralelismo |
| `dek_cifrada` | DEK encapsulada por AES-GCM (texto cifrado + tag) |
| `dek_nonce` | Nonce de 12 bytes do encapsulamento |
| `criado_em` / `atualizado_em` | Auditoria temporal |

Definição: `database/DDL/initial-schema.sql` e `database/migrations/V002__chaves_usuario.sql`.

### 3.3 Regras implementadas

- A DEK nunca é persistida em texto puro.
- A KEK nunca é persistida.
- A senha mestra nunca é persistida.
- A DEK é desembrulhada apenas em memória, após autenticação, e guardada em `SessaoUsuario`.
- `SessaoUsuario.encerrar()` zera a referência à DEK; novas leituras passam a falhar.
- Troca de senha mestra apenas reencapsula a DEK com uma nova KEK e um novo salt; as credenciais **não** são recifradas.
- `GerenciadorChaves` zera buffers de KEK e DEK em blocos `finally`.
- A recuperação de acesso não foi implementada; `chave_recuperacao_hash` permanece reservado e sem fluxo associado.

### 3.4 Fluxos

1. **Cadastro:** gera salt e DEK; deriva a KEK; encapsula a DEK; grava `usuarios` e `chaves_usuario` na mesma transação; devolve a DEK em memória.
2. **Login:** verifica `senha_hash`; deriva a KEK com o salt/parâmetros persistidos; desencapsula a DEK; cria a sessão.
3. **Credencial:** cifra/decifra com a DEK da sessão; nunca usa `senha_hash`.
4. **Alteração de senha:** confirma a senha atual, desencapsula a DEK, gera novo salt, reencapsula e atualiza `usuarios.senha_hash` e `chaves_usuario` na mesma transação.

---

## 4. HIBP e privacidade

- SHA-1 é usado exclusivamente para compatibilidade com o protocolo Pwned Passwords.
- Apenas o prefixo de 5 caracteres do hash SHA-1 é enviado.
- O sufixo é comparado localmente.
- A senha original e o hash completo nunca são enviados.
- A chamada usa `Add-Padding: true` e timeout de conexão/requisição.
- Falhas de rede ou respostas inválidas produzem `INDISPONIVEL`, sem afirmar que a senha está segura.
- Senhas e hashes não são registrados em logs.
- A integração é acionada pela camada Service, nunca pelos DAOs ou pela UI.

Implementação: `integration/hibp/HibpClient` e `integration/hibp/ResultadoHibp`.

---

## 5. Propriedade dos dados

- Toda consulta, atualização ou exclusão de cofre, categoria ou credencial inclui o usuário autenticado.
- O banco reforça a propriedade com FKs compostas.
- Conhecer um ID não autoriza acesso.
- A camada Service valida a propriedade antes de chamar o DAO; o DAO também inclui `usuario_id` nas condições SQL.
- Categoria opcional só é aceita se pertencer ao mesmo usuário do cofre.

---

## 6. Segredos e configuração

- Credenciais do banco vêm de `PASSGUARDIAN_DB_URL`, `PASSGUARDIAN_DB_USER` e `PASSGUARDIAN_DB_PASSWORD`.
- `.env` e `database/DDL/create-app-user.sql` são ignorados pelo Git.
- Nenhuma chave, senha ou token é versionado.
- Logs não devem conter senhas, hashes completos, nonces ou chaves.
- O usuário MySQL da aplicação não é `root` e tem apenas permissões DML.

---

## 7. Testes de segurança

Cobertura automatizada em `src/test/java`:

- `PasswordHasherTest`: formato, verificação, salt aleatório, hash malformado e senha vazia.
- `AesGcmCipherTest`: ida e volta, chave incorreta, adulteração, nonce inválido, chave de 128 bits e cópia defensiva.
- `HibpClientTest`: SHA-1 conhecido, parsing do sufixo, contagem inválida e indisponibilidade.
- `AnalisadorSenhaTest`: pontuação por comprimento e variedade, classificação, senhas comuns, sequências, repetições, anos, sufixos e limites.
- `GeradorSenhaTest`: `SecureRandom`, comprimento, grupos selecionados, garantia de um caractere por grupo e análise do resultado.
- `CredencialFiltroTest`: busca sem distinção de caixa e filtros simultâneos por categoria e cofre.
- `CredencialTest` / `UsuarioTest`: cópias defensivas e `toString` sem segredos.
- `FluxoAplicacaoIntegrationTest`: cadastro/login, desbloqueio da mesma DEK, isolamento entre usuários, bloqueio de exclusão com dependentes, troca de senha mestra, categoria duplicada e preenchimento de `forca`/`nivel_forca`.

---

## 8. Itens ainda não implementados

1. Fluxo de recuperação de acesso.
2. Proteção contra captura de tela ou keylog no ambiente do usuário.

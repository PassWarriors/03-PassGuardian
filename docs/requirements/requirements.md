# Requisitos — PASSGUARDIAN

**Versão:** 1.2

**Escopo:** aplicação de terminal Java 17, MySQL 8, MVC + DAO + Service.

---

## 1. Requisitos funcionais

| ID | Requisito | Camadas envolvidas |
|---|---|---|
| RF01 | Cadastrar usuário com nome, e-mail único e senha de autenticação. | UI, Controller, Service, DAO, Security |
| RF02 | Autenticar usuário por e-mail e senha, sem armazenar senha em claro. | UI, Controller, Service, DAO, Security |
| RF03 | Criar, listar, atualizar e excluir cofres pertencentes ao usuário autenticado. | UI, Controller, Service, DAO |
| RF04 | Criar, listar, atualizar e excluir categorias do usuário, sem duplicidade de nome. | UI, Controller, Service, DAO |
| RF05 | Criar, listar, atualizar e excluir credenciais em um cofre, com categoria opcional. | UI, Controller, Service, DAO, Security |
| RF06 | Criptografar a senha da credencial antes de persistir e descriptografar somente em operação autorizada. | Service, Security, DAO |
| RF07 | Analisar a força da senha, preencher `forca`/`nivel_forca` e apresentar classificação, problemas e recomendações. | Service, Security, UI |
| RF08 | Verificar vazamento de senha via HIBP por k-Anonymity, sem enviar a senha ou o hash completo. | Service, Integration HIBP |
| RF09 | Persistir todos os dados em MySQL 8, respeitando a propriedade por usuário. | DAO, Database |
| RF10 | Alterar a senha mestra reencapsulando a DEK sem recifrar as credenciais. | UI, Controller, Service, DAO, Security |
| RF11 | Revelar a senha de uma credencial somente após autenticação e mediante ação explícita. | UI, Controller, Service, Security |
| RF12 | Gerar senhas com `SecureRandom`, permitir configurar comprimento e grupos e garantir ao menos um caractere de cada grupo selecionado. | UI, Controller, Service, Security |
| RF13 | Exibir dashboard com total de credenciais, contagem por categoria e os quatro registros mais recentes. | UI, Controller, Service, DAO |

---

## 2. Requisitos não funcionais

| ID | Requisito |
|---|---|
| RNF01 | Java 17, Maven, JDBC e MySQL 8; sem Spring/Hibernate/JPA. |
| RNF02 | Arquitetura MVC + DAO + Service, com injeção de dependências por construtor. |
| RNF03 | Nenhuma senha, chave ou token em texto puro no repositório. |
| RNF04 | Consultas parametrizadas e proteção contra SQL injection. |
| RNF05 | Todas as operações de dados devem validar o proprietário. |
| RNF06 | Exclusões devem respeitar a integridade referencial, sem cascata destrutiva. |
| RNF07 | A interface não pode conter SQL, criptografia ou regras de negócio. |
| RNF08 | O código deve ser compatível com Java 17 e testável com JUnit 5. |
| RNF09 | A aplicação deve operar localmente com MySQL em `127.0.0.1`. |
| RNF10 | Logs não devem expor dados sensíveis. |
| RNF11 | A interface deve ser exclusivamente de terminal, sem Swing ou JavaFX. |
| RNF12 | A interface deve usar cores ANSI de 24 bits quando disponíveis e funcionar sem cores e com molduras ASCII. |
| RNF13 | A leitura de senhas deve usar `Console.readPassword()` quando o terminal oferecer suporte. |

---

## 3. Regras de negócio

1. O e-mail do usuário é único.
2. O nome da categoria é único por usuário.
3. Todo cofre pertence a exatamente um usuário.
4. Toda credencial pertence a exatamente um cofre.
5. A categoria é opcional na credencial.
6. A categoria, quando informada, deve pertencer ao mesmo usuário do cofre.
7. Um usuário não pode acessar dados de outro apenas conhecendo IDs.
8. A senha de autenticação nunca é armazenada em claro.
9. A senha da credencial é armazenada cifrada, com nonce próprio.
10. Excluir usuário, cofre ou categoria com dependentes deve ser bloqueado ou tratado explicitamente pelo Service.

---

## 4. Fora do escopo inicial

- Recuperação de acesso implementada de forma improvisada.
- Compartilhamento de cofres entre usuários.
- Sincronização em nuvem.
- Aplicativo mobile.
- Cópia de senhas para a área de transferência.

---

## 5. Critérios gerais de aceitação

- O schema pode ser criado em MySQL 8 sem erros.
- As classes Model refletem o DER.
- Os DAOs usam `PreparedStatement` e try-with-resources.
- As consultas de dados incluem o proprietário.
- Os Services concentram regras de negócio e transações.
- Os Controllers não contêm SQL nem criptografia.
- A UI não acessa o banco diretamente.
- Os testes unitários não dependem de dados reais.
- Os testes de integração usam banco separado e são habilitados por variável de ambiente.
- A compilação e a suíte de testes são validadas com JDK 17 e Maven antes de qualquer declaração de conclusão.

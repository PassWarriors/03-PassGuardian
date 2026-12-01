-- ============================================================
-- PASSGUARDIAN — migração V002
-- Material de chave por usuário: salt do KDF, parâmetros Argon2id
-- e DEK encapsulada por AES-GCM.
--
-- Esta tabela é infraestrutura de segurança, não uma das quatro
-- entidades de domínio. A senha mestra e a KEK nunca são persistidas.
-- ============================================================

USE `passguardian`;

CREATE TABLE IF NOT EXISTS `chaves_usuario` (
  `usuario_id` BIGINT NOT NULL,
  `versao` INT NOT NULL DEFAULT 1,
  `kdf_salt` VARBINARY(32) NOT NULL,
  `kdf_memoria_kb` INT NOT NULL,
  `kdf_iteracoes` INT NOT NULL,
  `kdf_paralelismo` INT NOT NULL,
  `dek_cifrada` VARBINARY(128) NOT NULL,
  `dek_nonce` VARBINARY(12) NOT NULL,
  `criado_em` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `atualizado_em` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
    ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`usuario_id`),
  CONSTRAINT `fk_chaves_usuario`
    FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`)
    ON DELETE RESTRICT
    ON UPDATE CASCADE,
  CONSTRAINT `chk_chaves_salt`
    CHECK (OCTET_LENGTH(`kdf_salt`) >= 16),
  CONSTRAINT `chk_chaves_parametros`
    CHECK (`kdf_memoria_kb` > 0 AND `kdf_iteracoes` > 0 AND `kdf_paralelismo` > 0),
  CONSTRAINT `chk_chaves_nonce`
    CHECK (OCTET_LENGTH(`dek_nonce`) = 12)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci;

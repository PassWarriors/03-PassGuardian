-- ============================================================
-- PASSGUARDIAN — schema inicial
-- MySQL 8.0+, InnoDB, utf8mb4
-- Script idempotente: não remove dados existentes.
-- ============================================================

CREATE DATABASE IF NOT EXISTS `passguardian`
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE `passguardian`;

-- ------------------------------------------------------------
-- Usuários
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `usuarios` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `nome` VARCHAR(120) NOT NULL,
  `email` VARCHAR(254) NOT NULL,
  `senha_hash` VARCHAR(255) NOT NULL,
  `chave_recuperacao_hash` VARCHAR(255) NULL,
  `criado_em` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_usuarios_email` (`email`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- Cofres
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `cofres` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `usuario_id` BIGINT NOT NULL,
  `nome` VARCHAR(120) NOT NULL,
  `criado_em` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_cofres_id_usuario` (`id`, `usuario_id`),
  KEY `idx_cofres_usuario` (`usuario_id`),
  CONSTRAINT `fk_cofres_usuario`
    FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`)
    ON DELETE RESTRICT
    ON UPDATE CASCADE
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- Categorias
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `categorias` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `usuario_id` BIGINT NOT NULL,
  `nome` VARCHAR(80) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_categorias_usuario_nome` (`usuario_id`, `nome`),
  UNIQUE KEY `uk_categorias_id_usuario` (`id`, `usuario_id`),
  CONSTRAINT `fk_categorias_usuario`
    FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`)
    ON DELETE RESTRICT
    ON UPDATE CASCADE
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- Credenciais
--
-- usuario_id é uma coluna de integridade: permite as FKs
-- compostas que garantem que cofre e categoria pertencem
-- ao mesmo usuário da credencial.
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `credenciais` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `usuario_id` BIGINT NOT NULL,
  `cofre_id` BIGINT NOT NULL,
  `categoria_id` BIGINT NULL,
  `titulo` VARCHAR(120) NOT NULL,
  `login` VARCHAR(255) NOT NULL,
  `senha_cifrada` BLOB NOT NULL,
  `nonce` VARBINARY(12) NOT NULL,
  `url` VARCHAR(2048) NULL,
  `observacoes` TEXT NULL,
  `forca` INT NULL,
  `nivel_forca` VARCHAR(40) NULL,
  `criado_em` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `atualizado_em` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
    ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_credenciais_usuario` (`usuario_id`),
  KEY `idx_credenciais_cofre` (`cofre_id`, `usuario_id`),
  KEY `idx_credenciais_categoria` (`categoria_id`, `usuario_id`),
  CONSTRAINT `fk_credenciais_usuario`
    FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`)
    ON DELETE RESTRICT
    ON UPDATE CASCADE,
  CONSTRAINT `fk_credenciais_cofre_usuario`
    FOREIGN KEY (`cofre_id`, `usuario_id`)
    REFERENCES `cofres` (`id`, `usuario_id`)
    ON DELETE RESTRICT
    ON UPDATE CASCADE,
  CONSTRAINT `fk_credenciais_categoria_usuario`
    FOREIGN KEY (`categoria_id`, `usuario_id`)
    REFERENCES `categorias` (`id`, `usuario_id`)
    ON DELETE RESTRICT
    ON UPDATE CASCADE,
  CONSTRAINT `chk_credenciais_nonce_gcm`
    CHECK (OCTET_LENGTH(`nonce`) = 12)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- Material de chave por usuário
--
-- Infraestrutura de segurança, não uma entidade de domínio.
-- A senha mestra e a KEK nunca são persistidas; apenas a DEK
-- encapsulada por AES-GCM e os parâmetros do Argon2id.
-- ------------------------------------------------------------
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

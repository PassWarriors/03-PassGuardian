-- ============================================================
-- PASSGUARDIAN — migração V001
-- Schema inicial: usuários, cofres, categorias e credenciais.
-- Pré-requisito: banco `passguardian` criado.
-- Mantenha este arquivo sincronizado com
-- database/DDL/initial-schema.sql.
-- ============================================================

USE `passguardian`;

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

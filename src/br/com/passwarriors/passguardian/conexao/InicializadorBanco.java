package br.com.passwarriors.passguardian.conexao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Verifica e cria o banco e as tabelas usadas pelo PassGuardian.
 */
public class InicializadorBanco {

    private final Conexao conexao;

    public InicializadorBanco(Conexao conexao) {
        this.conexao = conexao;
    }

    public boolean bancoExiste() throws SQLException {
        String sql = """
                SELECT SCHEMA_NAME
                FROM INFORMATION_SCHEMA.SCHEMATA
                WHERE SCHEMA_NAME = ?
                """;

        try (Connection conn = conexao.getConexaoServidor();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, Conexao.NOME_BANCO);

            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    public void criarBanco() throws SQLException {
        String sql = "CREATE DATABASE IF NOT EXISTS " + Conexao.NOME_BANCO
                + " CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci";

        try (Connection conn = conexao.getConexaoServidor();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.executeUpdate();
            System.out.println("Banco de dados " + Conexao.NOME_BANCO + " criado com sucesso!");
        }
    }

    public boolean prepararBanco(boolean autorizarCriacao) throws SQLException {
        if (bancoExiste()) {
            System.out.println("Banco de dados " + Conexao.NOME_BANCO + " encontrado!");
            return true;
        }

        if (!autorizarCriacao) {
            System.out.println("Criação do banco não autorizada.");
            return false;
        }

        criarBanco();
        return bancoExiste();
    }

    public boolean tabelasExistem() throws SQLException {
        String sql = """
                SELECT COUNT(*)
                FROM INFORMATION_SCHEMA.TABLES
                WHERE TABLE_SCHEMA = ?
                  AND TABLE_NAME IN ('tbUsuario', 'tbCredencial')
                  AND TABLE_TYPE = 'BASE TABLE'
                """;

        try (Connection conn = conexao.getConexaoPassGuardian();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, Conexao.NOME_BANCO);

            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() && rs.getInt(1) == 2;
            }
        }
    }

    public void criarTabelas() throws SQLException {
        String sqlUsuario = """
                CREATE TABLE IF NOT EXISTS tbUsuario (
                    id INT AUTO_INCREMENT PRIMARY KEY,
                    nome VARCHAR(100) NOT NULL,
                    email VARCHAR(150) NOT NULL UNIQUE,
                    senha_hash VARCHAR(255) NOT NULL,
                    salt_autenticacao VARCHAR(64) NOT NULL,
                    salt_criptografia VARCHAR(64) NOT NULL
                ) ENGINE=InnoDB
                """;

        String sqlCredencial = """
                CREATE TABLE IF NOT EXISTS tbCredencial (
                    id INT AUTO_INCREMENT PRIMARY KEY,
                    usuario_id INT NOT NULL,
                    servico VARCHAR(100) NOT NULL,
                    login VARCHAR(150) NOT NULL,
                    senha_cifrada TEXT NOT NULL,
                    iv VARCHAR(64) NOT NULL,
                    observacoes VARCHAR(255),
                    CONSTRAINT fk_credencial_usuario
                        FOREIGN KEY (usuario_id) REFERENCES tbUsuario(id)
                        ON DELETE CASCADE
                ) ENGINE=InnoDB
                """;

        try (Connection conn = conexao.getConexaoPassGuardian()) {

            try (PreparedStatement stmt = conn.prepareStatement(sqlUsuario)) {
                stmt.executeUpdate();
            }

            try (PreparedStatement stmt = conn.prepareStatement(sqlCredencial)) {
                stmt.executeUpdate();
            }

            System.out.println("Tabelas tbUsuario e tbCredencial criadas com sucesso!");
        }
    }

    public boolean prepararTabelas(boolean autorizarCriacao) throws SQLException {
        if (tabelasExistem()) {
            System.out.println("Tabelas do PassGuardian encontradas!");
            return true;
        }

        if (!autorizarCriacao) {
            System.out.println("Criação das tabelas não autorizada.");
            return false;
        }

        criarTabelas();
        return tabelasExistem();
    }
}

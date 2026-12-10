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
        String sql = "SELECT SCHEMA_NAME\n"
                + "FROM INFORMATION_SCHEMA.SCHEMATA\n"
                + "WHERE SCHEMA_NAME = ?";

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
        String sql = "SELECT COUNT(*)\n"
                + "FROM INFORMATION_SCHEMA.TABLES\n"
                + "WHERE TABLE_SCHEMA = ?\n"
                + "  AND TABLE_NAME IN ('tbUsuario', 'tbSenha')\n"
                + "  AND TABLE_TYPE = 'BASE TABLE'";

        try (Connection conn = conexao.getConexaoPassGuardian();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, Conexao.NOME_BANCO);

            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() && rs.getInt(1) == 2;
            }
        }
    }

    /**
     * Verifica se a tabela antiga {@code tbCredencial} ainda existe.
     */
    public boolean tabelaAntigaExiste() throws SQLException {
        String sql = "SELECT COUNT(*)\n"
                + "FROM INFORMATION_SCHEMA.TABLES\n"
                + "WHERE TABLE_SCHEMA = ?\n"
                + "  AND TABLE_NAME = 'tbCredencial'\n"
                + "  AND TABLE_TYPE = 'BASE TABLE'";

        try (Connection conn = conexao.getConexaoPassGuardian();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, Conexao.NOME_BANCO);

            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    /**
     * Renomeia a tabela antiga preservando os dados já gravados.
     */
    public void migrarTabelaAntiga() throws SQLException {
        // Nome legado mantido apenas para localizar a tabela da versão anterior.
        String sql = "RENAME TABLE tbCredencial TO tbSenha";

        try (Connection conn = conexao.getConexaoPassGuardian();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.executeUpdate();
            System.out.println("Tabela tbCredencial renomeada para tbSenha (dados preservados).");
        }
    }

    public void criarTabelas() throws SQLException {
        String sqlUsuario = "CREATE TABLE IF NOT EXISTS tbUsuario (\n"
                + "    id INT AUTO_INCREMENT PRIMARY KEY,\n"
                + "    nome VARCHAR(100) NOT NULL,\n"
                + "    email VARCHAR(150) NOT NULL UNIQUE,\n"
                + "    senha_hash VARCHAR(255) NOT NULL,\n"
                + "    salt_autenticacao VARCHAR(64) NOT NULL,\n"
                + "    salt_criptografia VARCHAR(64) NOT NULL\n"
                + ") ENGINE=InnoDB";

        String sqlSenha = "CREATE TABLE IF NOT EXISTS tbSenha (\n"
                + "    id INT AUTO_INCREMENT PRIMARY KEY,\n"
                + "    usuario_id INT NOT NULL,\n"
                + "    servico VARCHAR(100) NOT NULL,\n"
                + "    login VARCHAR(150) NOT NULL,\n"
                + "    senha_cifrada TEXT NOT NULL,\n"
                + "    iv VARCHAR(64) NOT NULL,\n"
                + "    observacoes VARCHAR(255),\n"
                + "    CONSTRAINT fk_senha_usuario\n"
                + "        FOREIGN KEY (usuario_id) REFERENCES tbUsuario(id)\n"
                + "        ON DELETE CASCADE\n"
                + ") ENGINE=InnoDB";

        try (Connection conn = conexao.getConexaoPassGuardian()) {

            try (PreparedStatement stmt = conn.prepareStatement(sqlUsuario)) {
                stmt.executeUpdate();
            }

            try (PreparedStatement stmt = conn.prepareStatement(sqlSenha)) {
                stmt.executeUpdate();
            }

            System.out.println("Tabelas tbUsuario e tbSenha criadas com sucesso!");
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

        if (tabelaAntigaExiste()) {
            migrarTabelaAntiga();
        }

        criarTabelas();
        return tabelasExistem();
    }
}

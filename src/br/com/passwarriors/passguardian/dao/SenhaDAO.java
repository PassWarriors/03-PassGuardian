package br.com.passwarriors.passguardian.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import br.com.passwarriors.passguardian.conexao.Conexao;
import br.com.passwarriors.passguardian.modelo.Senha;

/**
 * Acesso à tabela tbSenha.
 *
 * <p>Todas as consultas de leitura, alteração e exclusão usam também o
 * usuario_id para impedir que uma conta acesse dados de outra.</p>
 */
public class SenhaDAO implements SenhaRepositorio {

    private final Conexao conexao;

    public SenhaDAO(Conexao conexao) {
        this.conexao = conexao;
    }

    private Connection obterConexao() throws SQLException {
        return conexao.getConexaoPassGuardian();
    }

    public boolean adicionar(Senha senha) throws SQLException {
        String sql = """
                INSERT INTO tbSenha
                    (usuario_id, servico, login, senha_cifrada, iv, observacoes)
                VALUES
                    (?, ?, ?, ?, ?, ?)
                """;

        try (Connection conn = obterConexao();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, senha.getUsuarioId());
            stmt.setString(2, senha.getServico());
            stmt.setString(3, senha.getLogin());
            stmt.setString(4, senha.getSenhaCifrada());
            stmt.setString(5, senha.getIv());
            stmt.setString(6, senha.getObservacoes());

            return stmt.executeUpdate() > 0;
        }
    }

    public List<Senha> listarPorUsuario(int usuarioId) throws SQLException {
        String sql = """
                SELECT id, usuario_id, servico, login, senha_cifrada, iv, observacoes
                FROM tbSenha
                WHERE usuario_id = ?
                ORDER BY servico, id
                """;

        List<Senha> senhas = new ArrayList<>();

        try (Connection conn = obterConexao();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, usuarioId);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    senhas.add(mapear(rs));
                }
            }
        }

        return senhas;
    }

    public List<Senha> buscarPorServico(int usuarioId, String termo) throws SQLException {
        String sql = """
                SELECT id, usuario_id, servico, login, senha_cifrada, iv, observacoes
                FROM tbSenha
                WHERE usuario_id = ?
                  AND servico LIKE ?
                ORDER BY servico, id
                """;

        List<Senha> senhas = new ArrayList<>();

        try (Connection conn = obterConexao();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, usuarioId);
            stmt.setString(2, "%" + termo + "%");

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    senhas.add(mapear(rs));
                }
            }
        }

        return senhas;
    }

    public Senha buscarPorId(int id, int usuarioId) throws SQLException {
        String sql = """
                SELECT id, usuario_id, servico, login, senha_cifrada, iv, observacoes
                FROM tbSenha
                WHERE id = ?
                  AND usuario_id = ?
                """;

        try (Connection conn = obterConexao();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);
            stmt.setInt(2, usuarioId);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapear(rs);
                }
            }
        }

        return null;
    }

    public boolean atualizar(Senha senha) throws SQLException {
        String sql = """
                UPDATE tbSenha
                SET servico = ?,
                    login = ?,
                    senha_cifrada = ?,
                    iv = ?,
                    observacoes = ?
                WHERE id = ?
                  AND usuario_id = ?
                """;

        try (Connection conn = obterConexao();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, senha.getServico());
            stmt.setString(2, senha.getLogin());
            stmt.setString(3, senha.getSenhaCifrada());
            stmt.setString(4, senha.getIv());
            stmt.setString(5, senha.getObservacoes());
            stmt.setInt(6, senha.getId());
            stmt.setInt(7, senha.getUsuarioId());

            return stmt.executeUpdate() > 0;
        }
    }

    public boolean excluir(int id, int usuarioId) throws SQLException {
        String sql = "DELETE FROM tbSenha WHERE id = ? AND usuario_id = ?";

        try (Connection conn = obterConexao();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);
            stmt.setInt(2, usuarioId);

            boolean excluiu = stmt.executeUpdate() > 0;

            if (excluiu) {
                reajustarAutoIncremento(conn);
            }

            return excluiu;
        }
    }

    /**
     * Recalcula o próximo ID depois de uma exclusão.
     *
     * <p>O MySQL não diminui o {@code AUTO_INCREMENT} sozinho quando o
     * último registro é removido. O contador é ajustado para
     * {@code MAX(id) + 1}: assim, ao excluir a senha de maior ID, a
     * próxima inserção reutiliza esse ID, e uma tabela vazia volta ao ID 1.</p>
     */
    private void reajustarAutoIncremento(Connection conn) throws SQLException {
        int proximoId;

        try (PreparedStatement stmt = conn.prepareStatement(
                "SELECT COALESCE(MAX(id), 0) + 1 FROM tbSenha");
             ResultSet rs = stmt.executeQuery()) {

            rs.next();
            proximoId = rs.getInt(1);
        }

        try (PreparedStatement stmt = conn.prepareStatement(
                "ALTER TABLE tbSenha AUTO_INCREMENT = " + proximoId)) {

            stmt.executeUpdate();
        }
    }

    private Senha mapear(ResultSet rs) throws SQLException {
        return new Senha(
                rs.getInt("id"),
                rs.getInt("usuario_id"),
                rs.getString("servico"),
                rs.getString("login"),
                rs.getString("senha_cifrada"),
                rs.getString("iv"),
                rs.getString("observacoes")
        );
    }
}

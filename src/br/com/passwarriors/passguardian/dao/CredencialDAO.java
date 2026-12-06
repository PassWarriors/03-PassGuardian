package br.com.passwarriors.passguardian.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import br.com.passwarriors.passguardian.conexao.Conexao;
import br.com.passwarriors.passguardian.modelo.Credencial;

/**
 * Acesso à tabela tbCredencial.
 *
 * <p>Todas as consultas de leitura, alteração e exclusão usam também o
 * usuario_id para impedir que uma conta acesse dados de outra.</p>
 */
public class CredencialDAO {

    private final Conexao conexao;

    public CredencialDAO(Conexao conexao) {
        this.conexao = conexao;
    }

    private Connection obterConexao() throws SQLException {
        return conexao.getConexaoPassGuardian();
    }

    public boolean adicionar(Credencial credencial) throws SQLException {
        String sql = """
                INSERT INTO tbCredencial
                    (usuario_id, servico, login, senha_cifrada, iv, observacoes)
                VALUES
                    (?, ?, ?, ?, ?, ?)
                """;

        try (Connection conn = obterConexao();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, credencial.getUsuarioId());
            stmt.setString(2, credencial.getServico());
            stmt.setString(3, credencial.getLogin());
            stmt.setString(4, credencial.getSenhaCifrada());
            stmt.setString(5, credencial.getIv());
            stmt.setString(6, credencial.getObservacoes());

            return stmt.executeUpdate() > 0;
        }
    }

    public List<Credencial> listarPorUsuario(int usuarioId) throws SQLException {
        String sql = """
                SELECT id, usuario_id, servico, login, senha_cifrada, iv, observacoes
                FROM tbCredencial
                WHERE usuario_id = ?
                ORDER BY servico, id
                """;

        List<Credencial> credenciais = new ArrayList<>();

        try (Connection conn = obterConexao();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, usuarioId);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    credenciais.add(mapear(rs));
                }
            }
        }

        return credenciais;
    }

    public List<Credencial> buscarPorServico(int usuarioId, String termo) throws SQLException {
        String sql = """
                SELECT id, usuario_id, servico, login, senha_cifrada, iv, observacoes
                FROM tbCredencial
                WHERE usuario_id = ?
                  AND servico LIKE ?
                ORDER BY servico, id
                """;

        List<Credencial> credenciais = new ArrayList<>();

        try (Connection conn = obterConexao();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, usuarioId);
            stmt.setString(2, "%" + termo + "%");

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    credenciais.add(mapear(rs));
                }
            }
        }

        return credenciais;
    }

    public Credencial buscarPorId(int id, int usuarioId) throws SQLException {
        String sql = """
                SELECT id, usuario_id, servico, login, senha_cifrada, iv, observacoes
                FROM tbCredencial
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

    public boolean atualizar(Credencial credencial) throws SQLException {
        String sql = """
                UPDATE tbCredencial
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

            stmt.setString(1, credencial.getServico());
            stmt.setString(2, credencial.getLogin());
            stmt.setString(3, credencial.getSenhaCifrada());
            stmt.setString(4, credencial.getIv());
            stmt.setString(5, credencial.getObservacoes());
            stmt.setInt(6, credencial.getId());
            stmt.setInt(7, credencial.getUsuarioId());

            return stmt.executeUpdate() > 0;
        }
    }

    public boolean excluir(int id, int usuarioId) throws SQLException {
        String sql = "DELETE FROM tbCredencial WHERE id = ? AND usuario_id = ?";

        try (Connection conn = obterConexao();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);
            stmt.setInt(2, usuarioId);

            return stmt.executeUpdate() > 0;
        }
    }

    private Credencial mapear(ResultSet rs) throws SQLException {
        return new Credencial(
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

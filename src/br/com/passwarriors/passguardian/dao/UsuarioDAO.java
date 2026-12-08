package br.com.passwarriors.passguardian.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import br.com.passwarriors.passguardian.conexao.Conexao;
import br.com.passwarriors.passguardian.modelo.Usuario;

/**
 * Acesso à tabela tbUsuario.
 */
public class UsuarioDAO implements UsuarioRepositorio {

    private final Conexao conexao;

    public UsuarioDAO(Conexao conexao) {
        this.conexao = conexao;
    }

    private Connection obterConexao() throws SQLException {
        return conexao.getConexaoPassGuardian();
    }

    public boolean adicionar(Usuario usuario) throws SQLException {
        String sql = """
                INSERT INTO tbUsuario
                    (nome, email, senha_hash, salt_autenticacao, salt_criptografia)
                VALUES
                    (?, ?, ?, ?, ?)
                """;

        try (Connection conn = obterConexao();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, usuario.getNome());
            stmt.setString(2, usuario.getEmail());
            stmt.setString(3, usuario.getSenhaHash());
            stmt.setString(4, usuario.getSaltAutenticacao());
            stmt.setString(5, usuario.getSaltCriptografia());

            return stmt.executeUpdate() > 0;
        }
    }

    public Usuario buscarPorEmail(String email) throws SQLException {
        String sql = """
                SELECT id, nome, email, senha_hash,
                       salt_autenticacao, salt_criptografia
                FROM tbUsuario
                WHERE email = ?
                """;

        try (Connection conn = obterConexao();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, email);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return new Usuario(
                            rs.getInt("id"),
                            rs.getString("nome"),
                            rs.getString("email"),
                            rs.getString("senha_hash"),
                            rs.getString("salt_autenticacao"),
                            rs.getString("salt_criptografia")
                    );
                }
            }
        }

        return null;
    }

    @Override
    public List<Usuario> listarUsuarios() throws SQLException {
        String sql = """
                SELECT id, nome, email, senha_hash,
                       salt_autenticacao, salt_criptografia
                FROM tbUsuario
                ORDER BY nome, email
                """;

        List<Usuario> usuarios = new ArrayList<>();

        try (Connection conn = obterConexao();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                usuarios.add(new Usuario(
                        rs.getInt("id"),
                        rs.getString("nome"),
                        rs.getString("email"),
                        rs.getString("senha_hash"),
                        rs.getString("salt_autenticacao"),
                        rs.getString("salt_criptografia")
                ));
            }
        }

        return usuarios;
    }

}

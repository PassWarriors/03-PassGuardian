package br.com.passwarriors.passguardian.dao;

import br.com.passwarriors.passguardian.model.Usuario;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;

/**
 * Acesso à tabela {@code usuarios}.
 *
 * <p>Recebe a conexão do chamador para participar de transações controladas
 * pela camada de serviço. Não executa hash nem criptografia.</p>
 */
public class UsuarioDAO {

    private static final String COLUNAS =
            "id, nome, email, senha_hash, chave_recuperacao_hash, criado_em";

    public Usuario inserir(Connection conexao, Usuario usuario) throws SQLException {
        String sql = "INSERT INTO usuarios (nome, email, senha_hash, chave_recuperacao_hash) "
                + "VALUES (?, ?, ?, ?)";

        try (PreparedStatement comando = conexao.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            comando.setString(1, usuario.getNome());
            comando.setString(2, usuario.getEmail());
            comando.setString(3, usuario.getSenhaHash());
            comando.setString(4, usuario.getChaveRecuperacaoHash());

            int linhas = comando.executeUpdate();
            if (linhas != 1) {
                throw new SQLException("Falha ao inserir usuário: " + linhas + " linha(s) afetada(s).");
            }

            long id = DaoSupport.obterChaveGerada(comando, "usuário");
            return buscarPorId(conexao, id)
                    .orElseThrow(() -> new SQLException("Usuário inserido não foi encontrado pelo id " + id + "."));
        }
    }

    public Optional<Usuario> buscarPorId(Connection conexao, long id) throws SQLException {
        String sql = "SELECT " + COLUNAS + " FROM usuarios WHERE id = ?";

        try (PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, id);
            try (ResultSet resultado = comando.executeQuery()) {
                return resultado.next() ? Optional.of(mapear(resultado)) : Optional.empty();
            }
        }
    }

    public Optional<Usuario> buscarPorEmail(Connection conexao, String email) throws SQLException {
        String sql = "SELECT " + COLUNAS + " FROM usuarios WHERE email = ?";

        try (PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setString(1, email);
            try (ResultSet resultado = comando.executeQuery()) {
                return resultado.next() ? Optional.of(mapear(resultado)) : Optional.empty();
            }
        }
    }

    public boolean atualizar(Connection conexao, Usuario usuario) throws SQLException {
        if (usuario.getId() == null) {
            throw new IllegalArgumentException("Usuário sem id não pode ser atualizado.");
        }

        String sql = "UPDATE usuarios SET nome = ?, email = ?, senha_hash = ?, "
                + "chave_recuperacao_hash = ? WHERE id = ?";

        try (PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setString(1, usuario.getNome());
            comando.setString(2, usuario.getEmail());
            comando.setString(3, usuario.getSenhaHash());
            comando.setString(4, usuario.getChaveRecuperacaoHash());
            comando.setLong(5, usuario.getId());

            return comando.executeUpdate() > 0;
        }
    }

    public boolean excluir(Connection conexao, long id) throws SQLException {
        String sql = "DELETE FROM usuarios WHERE id = ?";

        try (PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, id);
            return comando.executeUpdate() > 0;
        }
    }

    private static Usuario mapear(ResultSet resultado) throws SQLException {
        return new Usuario(
                resultado.getLong("id"),
                resultado.getString("nome"),
                resultado.getString("email"),
                resultado.getString("senha_hash"),
                resultado.getString("chave_recuperacao_hash"),
                DaoSupport.getLocalDateTime(resultado, "criado_em"));
    }
}

package br.com.passwarriors.passguardian.dao;

import br.com.passwarriors.passguardian.model.Cofre;
import br.com.passwarriors.passguardian.model.Usuario;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Acesso à tabela {@code cofres}.
 *
 * <p>Todas as consultas de leitura, atualização e exclusão incluem o
 * proprietário. O usuário retornado no cofre é uma referência leve, sem
 * hashes de autenticação.</p>
 */
public class CofreDAO {

    private static final String SELECT_BASE =
            "SELECT c.id, c.nome, c.criado_em, "
            + "u.id AS usuario_id, u.nome AS usuario_nome, u.email AS usuario_email "
            + "FROM cofres c "
            + "JOIN usuarios u ON u.id = c.usuario_id ";

    public Cofre inserir(Connection conexao, Cofre cofre) throws SQLException {
        Long usuarioId = exigirUsuarioId(cofre);
        String sql = "INSERT INTO cofres (usuario_id, nome) VALUES (?, ?)";

        try (PreparedStatement comando = conexao.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            comando.setLong(1, usuarioId);
            comando.setString(2, cofre.getNome());

            int linhas = comando.executeUpdate();
            if (linhas != 1) {
                throw new SQLException("Falha ao inserir cofre: " + linhas + " linha(s) afetada(s).");
            }

            long id = DaoSupport.obterChaveGerada(comando, "cofre");
            return buscarPorIdEUsuario(conexao, id, usuarioId)
                    .orElseThrow(() -> new SQLException("Cofre inserido não foi encontrado pelo id " + id + "."));
        }
    }

    public Optional<Cofre> buscarPorIdEUsuario(Connection conexao, long id, long usuarioId)
            throws SQLException {
        String sql = SELECT_BASE + "WHERE c.id = ? AND c.usuario_id = ?";

        try (PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, id);
            comando.setLong(2, usuarioId);
            try (ResultSet resultado = comando.executeQuery()) {
                return resultado.next() ? Optional.of(mapear(resultado)) : Optional.empty();
            }
        }
    }

    public List<Cofre> listarPorUsuario(Connection conexao, long usuarioId) throws SQLException {
        String sql = SELECT_BASE + "WHERE c.usuario_id = ? ORDER BY c.nome, c.id";

        try (PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, usuarioId);
            try (ResultSet resultado = comando.executeQuery()) {
                List<Cofre> cofres = new ArrayList<>();
                while (resultado.next()) {
                    cofres.add(mapear(resultado));
                }
                return cofres;
            }
        }
    }

    public boolean atualizar(Connection conexao, Cofre cofre) throws SQLException {
        if (cofre.getId() == null) {
            throw new IllegalArgumentException("Cofre sem id não pode ser atualizado.");
        }
        Long usuarioId = exigirUsuarioId(cofre);

        String sql = "UPDATE cofres SET nome = ? WHERE id = ? AND usuario_id = ?";

        try (PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setString(1, cofre.getNome());
            comando.setLong(2, cofre.getId());
            comando.setLong(3, usuarioId);
            return comando.executeUpdate() > 0;
        }
    }

    public boolean excluir(Connection conexao, long id, long usuarioId) throws SQLException {
        String sql = "DELETE FROM cofres WHERE id = ? AND usuario_id = ?";

        try (PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, id);
            comando.setLong(2, usuarioId);
            return comando.executeUpdate() > 0;
        }
    }

    private static Long exigirUsuarioId(Cofre cofre) {
        if (cofre.getUsuario() == null || cofre.getUsuario().getId() == null) {
            throw new IllegalArgumentException("Cofre deve referenciar um usuário persistido.");
        }
        return cofre.getUsuario().getId();
    }

    private static Cofre mapear(ResultSet resultado) throws SQLException {
        Usuario usuario = new Usuario();
        usuario.setId(resultado.getLong("usuario_id"));
        usuario.setNome(resultado.getString("usuario_nome"));
        usuario.setEmail(resultado.getString("usuario_email"));

        return new Cofre(
                resultado.getLong("id"),
                usuario,
                resultado.getString("nome"),
                DaoSupport.getLocalDateTime(resultado, "criado_em"));
    }
}

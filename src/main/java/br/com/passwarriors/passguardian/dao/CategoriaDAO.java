package br.com.passwarriors.passguardian.dao;

import br.com.passwarriors.passguardian.model.Categoria;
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
 * Acesso à tabela {@code categorias}.
 *
 * <p>O nome é único por usuário, regra garantida pela constraint
 * {@code uk_categorias_usuario_nome}. A camada de serviço traduz a violação
 * para uma mensagem de negócio.</p>
 */
public class CategoriaDAO {

    private static final String SELECT_BASE =
            "SELECT c.id, c.nome, "
            + "u.id AS usuario_id, u.nome AS usuario_nome, u.email AS usuario_email "
            + "FROM categorias c "
            + "JOIN usuarios u ON u.id = c.usuario_id ";

    public Categoria inserir(Connection conexao, Categoria categoria) throws SQLException {
        Long usuarioId = exigirUsuarioId(categoria);
        String sql = "INSERT INTO categorias (usuario_id, nome) VALUES (?, ?)";

        try (PreparedStatement comando = conexao.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            comando.setLong(1, usuarioId);
            comando.setString(2, categoria.getNome());

            int linhas = comando.executeUpdate();
            if (linhas != 1) {
                throw new SQLException("Falha ao inserir categoria: " + linhas + " linha(s) afetada(s).");
            }

            long id = DaoSupport.obterChaveGerada(comando, "categoria");
            return buscarPorIdEUsuario(conexao, id, usuarioId)
                    .orElseThrow(() -> new SQLException("Categoria inserida não foi encontrada pelo id " + id + "."));
        }
    }

    public Optional<Categoria> buscarPorIdEUsuario(Connection conexao, long id, long usuarioId)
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

    public List<Categoria> listarPorUsuario(Connection conexao, long usuarioId) throws SQLException {
        String sql = SELECT_BASE + "WHERE c.usuario_id = ? ORDER BY c.nome, c.id";

        try (PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, usuarioId);
            try (ResultSet resultado = comando.executeQuery()) {
                List<Categoria> categorias = new ArrayList<>();
                while (resultado.next()) {
                    categorias.add(mapear(resultado));
                }
                return categorias;
            }
        }
    }

    public boolean atualizar(Connection conexao, Categoria categoria) throws SQLException {
        if (categoria.getId() == null) {
            throw new IllegalArgumentException("Categoria sem id não pode ser atualizada.");
        }
        Long usuarioId = exigirUsuarioId(categoria);

        String sql = "UPDATE categorias SET nome = ? WHERE id = ? AND usuario_id = ?";

        try (PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setString(1, categoria.getNome());
            comando.setLong(2, categoria.getId());
            comando.setLong(3, usuarioId);
            return comando.executeUpdate() > 0;
        }
    }

    public boolean excluir(Connection conexao, long id, long usuarioId) throws SQLException {
        String sql = "DELETE FROM categorias WHERE id = ? AND usuario_id = ?";

        try (PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, id);
            comando.setLong(2, usuarioId);
            return comando.executeUpdate() > 0;
        }
    }

    private static Long exigirUsuarioId(Categoria categoria) {
        if (categoria.getUsuario() == null || categoria.getUsuario().getId() == null) {
            throw new IllegalArgumentException("Categoria deve referenciar um usuário persistido.");
        }
        return categoria.getUsuario().getId();
    }

    private static Categoria mapear(ResultSet resultado) throws SQLException {
        Usuario usuario = new Usuario();
        usuario.setId(resultado.getLong("usuario_id"));
        usuario.setNome(resultado.getString("usuario_nome"));
        usuario.setEmail(resultado.getString("usuario_email"));

        return new Categoria(
                resultado.getLong("id"),
                usuario,
                resultado.getString("nome"));
    }
}

package br.com.passwarriors.passguardian.dao;

import br.com.passwarriors.passguardian.model.Categoria;
import br.com.passwarriors.passguardian.model.Cofre;
import br.com.passwarriors.passguardian.model.Credencial;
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
 * Acesso à tabela {@code credenciais}.
 *
 * <p>O DAO persiste {@code senha_cifrada} e {@code nonce} já produzidos pela
 * camada de segurança. Ele não cifra, não decifra e não valida regras de
 * força de senha.</p>
 *
 * <p>O {@code usuarioId} recebido nos métodos é o proprietário autenticado.
 * Ele é gravado em {@code credenciais.usuario_id} e incluído em todas as
 * condições de leitura, atualização e exclusão. As FKs compostas do banco
 * garantem que cofre e categoria pertencem a esse mesmo usuário.</p>
 */
public class CredencialDAO {

    private static final String SELECT_BASE =
            "SELECT cr.id, cr.titulo, cr.login, cr.senha_cifrada, cr.nonce, cr.url, "
            + "cr.observacoes, cr.forca, cr.nivel_forca, cr.criado_em, cr.atualizado_em, "
            + "co.id AS cofre_id, co.nome AS cofre_nome, co.criado_em AS cofre_criado_em, "
            + "ca.id AS categoria_id, ca.nome AS categoria_nome, "
            + "u.id AS usuario_id, u.nome AS usuario_nome, u.email AS usuario_email "
            + "FROM credenciais cr "
            + "JOIN cofres co ON co.id = cr.cofre_id AND co.usuario_id = cr.usuario_id "
            + "JOIN usuarios u ON u.id = cr.usuario_id "
            + "LEFT JOIN categorias ca ON ca.id = cr.categoria_id AND ca.usuario_id = cr.usuario_id ";

    public Credencial inserir(Connection conexao, Credencial credencial, long usuarioId)
            throws SQLException {
        Long cofreId = exigirCofreId(credencial);
        Long categoriaId = obterCategoriaId(credencial);

        String sql = "INSERT INTO credenciais "
                + "(usuario_id, cofre_id, categoria_id, titulo, login, senha_cifrada, nonce, "
                + "url, observacoes, forca, nivel_forca) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement comando = conexao.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            comando.setLong(1, usuarioId);
            comando.setLong(2, cofreId);
            DaoSupport.setLongOuNull(comando, 3, categoriaId);
            comando.setString(4, credencial.getTitulo());
            comando.setString(5, credencial.getLogin());
            comando.setBytes(6, credencial.getSenhaCifrada());
            comando.setBytes(7, credencial.getNonce());
            comando.setString(8, credencial.getUrl());
            comando.setString(9, credencial.getObservacoes());
            DaoSupport.setIntegerOuNull(comando, 10, credencial.getForca());
            comando.setString(11, credencial.getNivelForca());

            int linhas = comando.executeUpdate();
            if (linhas != 1) {
                throw new SQLException("Falha ao inserir credencial: " + linhas + " linha(s) afetada(s).");
            }

            long id = DaoSupport.obterChaveGerada(comando, "credencial");
            return buscarPorIdEUsuario(conexao, id, usuarioId)
                    .orElseThrow(() -> new SQLException(
                            "Credencial inserida não foi encontrada pelo id " + id + "."));
        }
    }

    public Optional<Credencial> buscarPorIdEUsuario(Connection conexao, long id, long usuarioId)
            throws SQLException {
        String sql = SELECT_BASE + "WHERE cr.id = ? AND cr.usuario_id = ?";

        try (PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, id);
            comando.setLong(2, usuarioId);
            try (ResultSet resultado = comando.executeQuery()) {
                return resultado.next() ? Optional.of(mapear(resultado)) : Optional.empty();
            }
        }
    }

    public List<Credencial> listarPorCofre(Connection conexao, long cofreId, long usuarioId)
            throws SQLException {
        String sql = SELECT_BASE
                + "WHERE cr.cofre_id = ? AND cr.usuario_id = ? "
                + "ORDER BY cr.titulo, cr.id";

        try (PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, cofreId);
            comando.setLong(2, usuarioId);
            return listar(comando);
        }
    }

    public List<Credencial> listarPorCategoria(Connection conexao, long categoriaId, long usuarioId)
            throws SQLException {
        String sql = SELECT_BASE
                + "WHERE cr.categoria_id = ? AND cr.usuario_id = ? "
                + "ORDER BY cr.titulo, cr.id";

        try (PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, categoriaId);
            comando.setLong(2, usuarioId);
            return listar(comando);
        }
    }

    public List<Credencial> listarPorUsuario(Connection conexao, long usuarioId) throws SQLException {
        String sql = SELECT_BASE + "WHERE cr.usuario_id = ? ORDER BY cr.titulo, cr.id";

        try (PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, usuarioId);
            return listar(comando);
        }
    }

    public boolean atualizar(Connection conexao, Credencial credencial, long usuarioId)
            throws SQLException {
        if (credencial.getId() == null) {
            throw new IllegalArgumentException("Credencial sem id não pode ser atualizada.");
        }
        Long cofreId = exigirCofreId(credencial);
        Long categoriaId = obterCategoriaId(credencial);

        String sql = "UPDATE credenciais SET cofre_id = ?, categoria_id = ?, titulo = ?, "
                + "login = ?, senha_cifrada = ?, nonce = ?, url = ?, observacoes = ?, "
                + "forca = ?, nivel_forca = ?, atualizado_em = CURRENT_TIMESTAMP "
                + "WHERE id = ? AND usuario_id = ?";

        try (PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, cofreId);
            DaoSupport.setLongOuNull(comando, 2, categoriaId);
            comando.setString(3, credencial.getTitulo());
            comando.setString(4, credencial.getLogin());
            comando.setBytes(5, credencial.getSenhaCifrada());
            comando.setBytes(6, credencial.getNonce());
            comando.setString(7, credencial.getUrl());
            comando.setString(8, credencial.getObservacoes());
            DaoSupport.setIntegerOuNull(comando, 9, credencial.getForca());
            comando.setString(10, credencial.getNivelForca());
            comando.setLong(11, credencial.getId());
            comando.setLong(12, usuarioId);
            return comando.executeUpdate() > 0;
        }
    }

    public boolean excluir(Connection conexao, long id, long usuarioId) throws SQLException {
        String sql = "DELETE FROM credenciais WHERE id = ? AND usuario_id = ?";

        try (PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, id);
            comando.setLong(2, usuarioId);
            return comando.executeUpdate() > 0;
        }
    }

    private static List<Credencial> listar(PreparedStatement comando) throws SQLException {
        try (ResultSet resultado = comando.executeQuery()) {
            List<Credencial> credenciais = new ArrayList<>();
            while (resultado.next()) {
                credenciais.add(mapear(resultado));
            }
            return credenciais;
        }
    }

    private static Long exigirCofreId(Credencial credencial) {
        if (credencial.getCofre() == null || credencial.getCofre().getId() == null) {
            throw new IllegalArgumentException("Credencial deve referenciar um cofre persistido.");
        }
        return credencial.getCofre().getId();
    }

    private static Long obterCategoriaId(Credencial credencial) {
        if (credencial.getCategoria() == null) {
            return null;
        }
        if (credencial.getCategoria().getId() == null) {
            throw new IllegalArgumentException("Categoria da credencial deve estar persistida.");
        }
        return credencial.getCategoria().getId();
    }

    private static Credencial mapear(ResultSet resultado) throws SQLException {
        Usuario usuario = new Usuario();
        usuario.setId(resultado.getLong("usuario_id"));
        usuario.setNome(resultado.getString("usuario_nome"));
        usuario.setEmail(resultado.getString("usuario_email"));

        Cofre cofre = new Cofre(
                resultado.getLong("cofre_id"),
                usuario,
                resultado.getString("cofre_nome"),
                DaoSupport.getLocalDateTime(resultado, "cofre_criado_em"));

        Categoria categoria = null;
        Long categoriaId = DaoSupport.getLongOuNull(resultado, "categoria_id");
        if (categoriaId != null) {
            categoria = new Categoria(categoriaId, usuario, resultado.getString("categoria_nome"));
        }

        return new Credencial(
                resultado.getLong("id"),
                resultado.getString("titulo"),
                resultado.getString("login"),
                resultado.getBytes("senha_cifrada"),
                resultado.getBytes("nonce"),
                resultado.getString("url"),
                resultado.getString("observacoes"),
                cofre,
                categoria,
                DaoSupport.getInteger(resultado, "forca"),
                resultado.getString("nivel_forca"),
                DaoSupport.getLocalDateTime(resultado, "criado_em"),
                DaoSupport.getLocalDateTime(resultado, "atualizado_em"));
    }
}

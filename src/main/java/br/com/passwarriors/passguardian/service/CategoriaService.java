package br.com.passwarriors.passguardian.service;

import br.com.passwarriors.passguardian.dao.CategoriaDAO;
import br.com.passwarriors.passguardian.dao.CredencialDAO;
import br.com.passwarriors.passguardian.database.DatabaseConnection;
import br.com.passwarriors.passguardian.model.Categoria;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * Casos de uso de categorias. O nome é único por usuário.
 */
public class CategoriaService {

    private final DatabaseConnection database;
    private final CategoriaDAO categoriaDAO;
    private final CredencialDAO credencialDAO;

    public CategoriaService(DatabaseConnection database, CategoriaDAO categoriaDAO,
                            CredencialDAO credencialDAO) {
        this.database = database;
        this.categoriaDAO = categoriaDAO;
        this.credencialDAO = credencialDAO;
    }

    public Categoria criar(SessaoUsuario sessao, String nome) {
        Sessoes.exigirAtiva(sessao);
        String nomeValidado = Validacoes.textoObrigatorio(nome, "nome da categoria", 80);

        try (Connection conexao = database.getConnection()) {
            Categoria categoria = new Categoria(sessao.getUsuario(), nomeValidado);
            return categoriaDAO.inserir(conexao, categoria);
        } catch (SQLException excecao) {
            if (SqlErrors.ehDuplicidade(excecao)) {
                throw new ServiceException("Já existe uma categoria com esse nome.", excecao);
            }
            throw new ServiceException("Não foi possível criar a categoria.", excecao);
        }
    }

    public List<Categoria> listar(SessaoUsuario sessao) {
        Sessoes.exigirAtiva(sessao);

        try (Connection conexao = database.getConnection()) {
            return categoriaDAO.listarPorUsuario(conexao, sessao.getUsuarioId());
        } catch (SQLException excecao) {
            throw new ServiceException("Não foi possível listar as categorias.", excecao);
        }
    }

    public Categoria buscar(SessaoUsuario sessao, long id) {
        Sessoes.exigirAtiva(sessao);

        try (Connection conexao = database.getConnection()) {
            return categoriaDAO.buscarPorIdEUsuario(conexao, id, sessao.getUsuarioId())
                    .orElseThrow(() -> new ServiceException("Categoria não encontrada."));
        } catch (SQLException excecao) {
            throw new ServiceException("Não foi possível consultar a categoria.", excecao);
        }
    }

    public Categoria renomear(SessaoUsuario sessao, long id, String novoNome) {
        Sessoes.exigirAtiva(sessao);
        String nomeValidado = Validacoes.textoObrigatorio(novoNome, "nome da categoria", 80);

        try (Connection conexao = database.getConnection()) {
            Categoria categoria = categoriaDAO.buscarPorIdEUsuario(
                            conexao, id, sessao.getUsuarioId())
                    .orElseThrow(() -> new ServiceException("Categoria não encontrada."));

            categoria.setNome(nomeValidado);
            if (!categoriaDAO.atualizar(conexao, categoria)) {
                throw new ServiceException("Categoria não encontrada.");
            }
            return categoria;
        } catch (ServiceException excecao) {
            throw excecao;
        } catch (SQLException excecao) {
            if (SqlErrors.ehDuplicidade(excecao)) {
                throw new ServiceException("Já existe uma categoria com esse nome.", excecao);
            }
            throw new ServiceException("Não foi possível renomear a categoria.", excecao);
        }
    }

    public void excluir(SessaoUsuario sessao, long id) {
        Sessoes.exigirAtiva(sessao);
        long usuarioId = sessao.getUsuarioId();

        try (Connection conexao = database.getConnection()) {
            if (categoriaDAO.buscarPorIdEUsuario(conexao, id, usuarioId).isEmpty()) {
                throw new ServiceException("Categoria não encontrada.");
            }
            if (!credencialDAO.listarPorCategoria(conexao, id, usuarioId).isEmpty()) {
                throw new ServiceException(
                        "A categoria possui credenciais e não pode ser excluída.");
            }
            if (!categoriaDAO.excluir(conexao, id, usuarioId)) {
                throw new ServiceException("Categoria não encontrada.");
            }
        } catch (ServiceException excecao) {
            throw excecao;
        } catch (SQLException excecao) {
            if (SqlErrors.ehViolacaoDeChaveEstrangeira(excecao)) {
                throw new ServiceException(
                        "A categoria possui credenciais e não pode ser excluída.", excecao);
            }
            throw new ServiceException("Não foi possível excluir a categoria.", excecao);
        }
    }
}

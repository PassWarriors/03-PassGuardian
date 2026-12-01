package br.com.passwarriors.passguardian.service;

import br.com.passwarriors.passguardian.dao.CofreDAO;
import br.com.passwarriors.passguardian.dao.CredencialDAO;
import br.com.passwarriors.passguardian.database.DatabaseConnection;
import br.com.passwarriors.passguardian.model.Cofre;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * Casos de uso de cofres. Toda operação é limitada ao usuário da sessão.
 */
public class CofreService {

    private final DatabaseConnection database;
    private final CofreDAO cofreDAO;
    private final CredencialDAO credencialDAO;

    public CofreService(DatabaseConnection database, CofreDAO cofreDAO,
                        CredencialDAO credencialDAO) {
        this.database = database;
        this.cofreDAO = cofreDAO;
        this.credencialDAO = credencialDAO;
    }

    public Cofre criar(SessaoUsuario sessao, String nome) {
        Sessoes.exigirAtiva(sessao);
        String nomeValidado = Validacoes.textoObrigatorio(nome, "nome do cofre", 120);

        try (Connection conexao = database.getConnection()) {
            Cofre cofre = new Cofre(sessao.getUsuario(), nomeValidado);
            return cofreDAO.inserir(conexao, cofre);
        } catch (SQLException excecao) {
            throw new ServiceException("Não foi possível criar o cofre.", excecao);
        }
    }

    public List<Cofre> listar(SessaoUsuario sessao) {
        Sessoes.exigirAtiva(sessao);

        try (Connection conexao = database.getConnection()) {
            return cofreDAO.listarPorUsuario(conexao, sessao.getUsuarioId());
        } catch (SQLException excecao) {
            throw new ServiceException("Não foi possível listar os cofres.", excecao);
        }
    }

    public Cofre buscar(SessaoUsuario sessao, long id) {
        Sessoes.exigirAtiva(sessao);

        try (Connection conexao = database.getConnection()) {
            return cofreDAO.buscarPorIdEUsuario(conexao, id, sessao.getUsuarioId())
                    .orElseThrow(() -> new ServiceException("Cofre não encontrado."));
        } catch (SQLException excecao) {
            throw new ServiceException("Não foi possível consultar o cofre.", excecao);
        }
    }

    public Cofre renomear(SessaoUsuario sessao, long id, String novoNome) {
        Sessoes.exigirAtiva(sessao);
        String nomeValidado = Validacoes.textoObrigatorio(novoNome, "nome do cofre", 120);

        try (Connection conexao = database.getConnection()) {
            Cofre cofre = cofreDAO.buscarPorIdEUsuario(conexao, id, sessao.getUsuarioId())
                    .orElseThrow(() -> new ServiceException("Cofre não encontrado."));

            cofre.setNome(nomeValidado);
            if (!cofreDAO.atualizar(conexao, cofre)) {
                throw new ServiceException("Cofre não encontrado.");
            }
            return cofre;
        } catch (SQLException excecao) {
            throw new ServiceException("Não foi possível renomear o cofre.", excecao);
        }
    }

    public void excluir(SessaoUsuario sessao, long id) {
        Sessoes.exigirAtiva(sessao);
        long usuarioId = sessao.getUsuarioId();

        try (Connection conexao = database.getConnection()) {
            if (cofreDAO.buscarPorIdEUsuario(conexao, id, usuarioId).isEmpty()) {
                throw new ServiceException("Cofre não encontrado.");
            }
            if (!credencialDAO.listarPorCofre(conexao, id, usuarioId).isEmpty()) {
                throw new ServiceException(
                        "O cofre possui credenciais e não pode ser excluído.");
            }
            if (!cofreDAO.excluir(conexao, id, usuarioId)) {
                throw new ServiceException("Cofre não encontrado.");
            }
        } catch (ServiceException excecao) {
            throw excecao;
        } catch (SQLException excecao) {
            if (SqlErrors.ehViolacaoDeChaveEstrangeira(excecao)) {
                throw new ServiceException(
                        "O cofre possui credenciais e não pode ser excluído.", excecao);
            }
            throw new ServiceException("Não foi possível excluir o cofre.", excecao);
        }
    }
}

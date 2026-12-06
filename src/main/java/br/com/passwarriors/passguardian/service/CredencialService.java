package br.com.passwarriors.passguardian.service;

import br.com.passwarriors.passguardian.dao.CategoriaDAO;
import br.com.passwarriors.passguardian.dao.CofreDAO;
import br.com.passwarriors.passguardian.dao.CredencialDAO;
import br.com.passwarriors.passguardian.database.DatabaseConnection;
import br.com.passwarriors.passguardian.integration.hibp.HibpClient;
import br.com.passwarriors.passguardian.integration.hibp.ResultadoHibp;
import br.com.passwarriors.passguardian.model.Categoria;
import br.com.passwarriors.passguardian.model.Cofre;
import br.com.passwarriors.passguardian.model.Credencial;
import br.com.passwarriors.passguardian.security.crypto.AesGcmCipher;
import br.com.passwarriors.passguardian.security.crypto.CriptografiaException;
import br.com.passwarriors.passguardian.security.crypto.TextoCifrado;
import br.com.passwarriors.passguardian.security.password.AnalisadorSenha;
import br.com.passwarriors.passguardian.security.password.AnaliseSenha;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * Casos de uso de credenciais.
 *
 * <p>A senha em claro nunca chega ao DAO: o serviço cifra com a DEK da sessão
 * e persiste apenas texto cifrado e nonce. A decifragem acontece somente em
 * operações explícitas de revelação ou verificação HIBP.</p>
 */
public class CredencialService {

    private final DatabaseConnection database;
    private final CredencialDAO credencialDAO;
    private final CofreDAO cofreDAO;
    private final CategoriaDAO categoriaDAO;
    private final AesGcmCipher aes;
    private final HibpClient hibpClient;
    private final AnalisadorSenha analisadorSenha;

    public CredencialService(DatabaseConnection database,
                             CredencialDAO credencialDAO,
                             CofreDAO cofreDAO,
                             CategoriaDAO categoriaDAO,
                             AesGcmCipher aes,
                             HibpClient hibpClient) {
        this(database, credencialDAO, cofreDAO, categoriaDAO, aes, hibpClient,
                new AnalisadorSenha());
    }

    public CredencialService(DatabaseConnection database,
                             CredencialDAO credencialDAO,
                             CofreDAO cofreDAO,
                             CategoriaDAO categoriaDAO,
                             AesGcmCipher aes,
                             HibpClient hibpClient,
                             AnalisadorSenha analisadorSenha) {
        this.database = database;
        this.credencialDAO = credencialDAO;
        this.cofreDAO = cofreDAO;
        this.categoriaDAO = categoriaDAO;
        this.aes = aes;
        this.hibpClient = hibpClient;
        this.analisadorSenha = analisadorSenha;
    }

    public Credencial criar(SessaoUsuario sessao,
                            long cofreId,
                            Long categoriaId,
                            String titulo,
                            String login,
                            String senha,
                            String url,
                            String observacoes) {
        Sessoes.exigirAtiva(sessao);
        DadosCredencial dados = validarDados(titulo, login, url, observacoes);
        if (senha == null || senha.isEmpty()) {
            throw new ServiceException("A senha da credencial é obrigatória.");
        }

        try (Connection conexao = database.getConnection()) {
            Cofre cofre = buscarCofre(conexao, sessao, cofreId);
            Categoria categoria = buscarCategoria(conexao, sessao, categoriaId);

            TextoCifrado protegida;
            try {
                protegida = aes.cifrar(senha, sessao.getChaveDados());
            } catch (CriptografiaException excecao) {
                throw new ServiceException("Não foi possível proteger a senha.", excecao);
            }

            AnaliseSenha analise = analisadorSenha.analisar(senha);
            Credencial credencial = new Credencial(
                    dados.titulo, dados.login,
                    protegida.getConteudo(), protegida.getNonce(),
                    cofre, categoria);
            credencial.setUrl(dados.url);
            credencial.setObservacoes(dados.observacoes);
            credencial.setForca(analise.pontuacao());
            credencial.setNivelForca(analise.classificacao().getRotulo());

            return credencialDAO.inserir(conexao, credencial, sessao.getUsuarioId());
        } catch (ServiceException excecao) {
            throw excecao;
        } catch (SQLException excecao) {
            throw new ServiceException("Não foi possível criar a credencial.", excecao);
        }
    }

    public List<Credencial> listarPorCofre(SessaoUsuario sessao, long cofreId) {
        Sessoes.exigirAtiva(sessao);

        try (Connection conexao = database.getConnection()) {
            buscarCofre(conexao, sessao, cofreId);
            return credencialDAO.listarPorCofre(
                    conexao, cofreId, sessao.getUsuarioId());
        } catch (ServiceException excecao) {
            throw excecao;
        } catch (SQLException excecao) {
            throw new ServiceException("Não foi possível listar as credenciais.", excecao);
        }
    }

    public List<Credencial> listarPorUsuario(SessaoUsuario sessao) {
        Sessoes.exigirAtiva(sessao);

        try (Connection conexao = database.getConnection()) {
            return credencialDAO.listarPorUsuario(conexao, sessao.getUsuarioId());
        } catch (SQLException excecao) {
            throw new ServiceException("Não foi possível listar as credenciais.", excecao);
        }
    }

    public Credencial buscar(SessaoUsuario sessao, long id) {
        Sessoes.exigirAtiva(sessao);

        try (Connection conexao = database.getConnection()) {
            return credencialDAO.buscarPorIdEUsuario(conexao, id, sessao.getUsuarioId())
                    .orElseThrow(() -> new ServiceException("Credencial não encontrada."));
        } catch (SQLException excecao) {
            throw new ServiceException("Não foi possível consultar a credencial.", excecao);
        }
    }

    public String revelarSenha(SessaoUsuario sessao, long id) {
        Sessoes.exigirAtiva(sessao);

        Credencial credencial;
        try (Connection conexao = database.getConnection()) {
            credencial = credencialDAO.buscarPorIdEUsuario(
                            conexao, id, sessao.getUsuarioId())
                    .orElseThrow(() -> new ServiceException("Credencial não encontrada."));
        } catch (SQLException excecao) {
            throw new ServiceException("Não foi possível consultar a credencial.", excecao);
        }

        try {
            return aes.decifrar(
                    credencial.getSenhaCifrada(),
                    credencial.getNonce(),
                    sessao.getChaveDados());
        } catch (CriptografiaException excecao) {
            throw new ServiceException("Não foi possível decifrar a senha.", excecao);
        }
    }

    public Credencial atualizar(SessaoUsuario sessao,
                                long id,
                                long cofreId,
                                Long categoriaId,
                                String titulo,
                                String login,
                                String novaSenha,
                                String url,
                                String observacoes) {
        Sessoes.exigirAtiva(sessao);
        DadosCredencial dados = validarDados(titulo, login, url, observacoes);
        long usuarioId = sessao.getUsuarioId();

        try (Connection conexao = database.getConnection()) {
            Credencial credencial = credencialDAO.buscarPorIdEUsuario(
                            conexao, id, usuarioId)
                    .orElseThrow(() -> new ServiceException("Credencial não encontrada."));

            Cofre cofre = buscarCofre(conexao, sessao, cofreId);
            Categoria categoria = buscarCategoria(conexao, sessao, categoriaId);

            credencial.setTitulo(dados.titulo);
            credencial.setLogin(dados.login);
            credencial.setUrl(dados.url);
            credencial.setObservacoes(dados.observacoes);
            credencial.setCofre(cofre);
            credencial.setCategoria(categoria);

            if (novaSenha != null && !novaSenha.isEmpty()) {
                try {
                    TextoCifrado protegida = aes.cifrar(novaSenha, sessao.getChaveDados());
                    credencial.setSenhaCifrada(protegida.getConteudo());
                    credencial.setNonce(protegida.getNonce());
                    AnaliseSenha analise = analisadorSenha.analisar(novaSenha);
                    credencial.setForca(analise.pontuacao());
                    credencial.setNivelForca(analise.classificacao().getRotulo());
                } catch (CriptografiaException excecao) {
                    throw new ServiceException("Não foi possível proteger a senha.", excecao);
                }
            }

            if (!credencialDAO.atualizar(conexao, credencial, usuarioId)) {
                throw new ServiceException("Credencial não encontrada.");
            }

            return credencialDAO.buscarPorIdEUsuario(conexao, id, usuarioId)
                    .orElseThrow(() -> new ServiceException("Credencial não encontrada."));
        } catch (ServiceException excecao) {
            throw excecao;
        } catch (SQLException excecao) {
            throw new ServiceException("Não foi possível atualizar a credencial.", excecao);
        }
    }

    public void excluir(SessaoUsuario sessao, long id) {
        Sessoes.exigirAtiva(sessao);

        try (Connection conexao = database.getConnection()) {
            if (!credencialDAO.excluir(conexao, id, sessao.getUsuarioId())) {
                throw new ServiceException("Credencial não encontrada.");
            }
        } catch (ServiceException excecao) {
            throw excecao;
        } catch (SQLException excecao) {
            throw new ServiceException("Não foi possível excluir a credencial.", excecao);
        }
    }

    /**
     * Decifra a senha em memória e consulta o HIBP. O resultado
     * {@link ResultadoHibp.Status#INDISPONIVEL} não deve ser tratado como
     * senha segura.
     */
    public ResultadoHibp verificarVazamento(SessaoUsuario sessao, long id) {
        String senha = revelarSenha(sessao, id);
        try {
            return hibpClient.consultar(senha);
        } finally {
            senha = null;
        }
    }

    private Cofre buscarCofre(Connection conexao, SessaoUsuario sessao, long cofreId)
            throws SQLException {
        return cofreDAO.buscarPorIdEUsuario(conexao, cofreId, sessao.getUsuarioId())
                .orElseThrow(() -> new ServiceException("Cofre não encontrado."));
    }

    private Categoria buscarCategoria(Connection conexao, SessaoUsuario sessao, Long categoriaId)
            throws SQLException {
        if (categoriaId == null) {
            return null;
        }
        if (categoriaId <= 0) {
            throw new ServiceException("Categoria inválida.");
        }
        return categoriaDAO.buscarPorIdEUsuario(
                        conexao, categoriaId, sessao.getUsuarioId())
                .orElseThrow(() -> new ServiceException("Categoria não encontrada."));
    }

    private static DadosCredencial validarDados(String titulo, String login,
                                                String url, String observacoes) {
        return new DadosCredencial(
                Validacoes.textoObrigatorio(titulo, "título", 120),
                Validacoes.textoObrigatorio(login, "login", 255),
                Validacoes.textoOpcional(url, "URL", 2048),
                Validacoes.textoOpcional(observacoes, "observações", 10_000));
    }

    private record DadosCredencial(String titulo, String login, String url, String observacoes) {
    }
}

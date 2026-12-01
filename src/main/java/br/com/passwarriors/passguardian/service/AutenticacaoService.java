package br.com.passwarriors.passguardian.service;

import br.com.passwarriors.passguardian.dao.UsuarioDAO;
import br.com.passwarriors.passguardian.database.DatabaseConnection;
import br.com.passwarriors.passguardian.model.Usuario;
import br.com.passwarriors.passguardian.security.crypto.CriptografiaException;
import br.com.passwarriors.passguardian.security.crypto.GerenciadorChaves;
import br.com.passwarriors.passguardian.security.hashing.PasswordHasher;

import javax.crypto.SecretKey;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;

/**
 * Casos de uso de cadastro, autenticação e troca de senha mestra.
 *
 * <p>O cadastro cria o usuário e o material de chave na mesma transação. A
 * autenticação verifica o hash Argon2id e desbloqueia a DEK com uma derivação
 * independente da senha mestra.</p>
 */
public class AutenticacaoService {

    private final DatabaseConnection database;
    private final UsuarioDAO usuarioDAO;
    private final PasswordHasher passwordHasher;
    private final GerenciadorChaves gerenciadorChaves;

    public AutenticacaoService(DatabaseConnection database,
                               UsuarioDAO usuarioDAO,
                               PasswordHasher passwordHasher,
                               GerenciadorChaves gerenciadorChaves) {
        this.database = database;
        this.usuarioDAO = usuarioDAO;
        this.passwordHasher = passwordHasher;
        this.gerenciadorChaves = gerenciadorChaves;
    }

    /**
     * Cadastra o usuário, cria a DEK e devolve uma sessão desbloqueada.
     */
    public SessaoUsuario cadastrar(String nome, String email, String senha) {
        String nomeValidado = Validacoes.textoObrigatorio(nome, "nome", 120);
        String emailValidado = Validacoes.email(email);
        Validacoes.senha(senha);

        String senhaHash = passwordHasher.gerarHash(senha);

        try (Connection conexao = database.getConnection()) {
            conexao.setAutoCommit(false);
            try {
                if (usuarioDAO.buscarPorEmail(conexao, emailValidado).isPresent()) {
                    throw new ServiceException("E-mail já cadastrado.");
                }

                Usuario usuario = new Usuario(nomeValidado, emailValidado, senhaHash, null);
                usuario = usuarioDAO.inserir(conexao, usuario);
                SecretKey chaveDados = gerenciadorChaves.criar(conexao, usuario.getId(), senha);

                conexao.commit();
                return new SessaoUsuario(semSegredos(usuario), chaveDados);
            } catch (ServiceException excecao) {
                conexao.rollback();
                throw excecao;
            } catch (SQLException excecao) {
                conexao.rollback();
                if (SqlErrors.ehDuplicidade(excecao)) {
                    throw new ServiceException("E-mail já cadastrado.", excecao);
                }
                throw new ServiceException("Não foi possível cadastrar o usuário.", excecao);
            }
        } catch (SQLException excecao) {
            throw new ServiceException("Não foi possível cadastrar o usuário.", excecao);
        }
    }

    /**
     * Autentica e desbloqueia a DEK. A mensagem de falha não revela se o
     * e-mail existe.
     */
    public SessaoUsuario autenticar(String email, String senha) {
        String emailValidado = Validacoes.email(email);
        if (senha == null || senha.isEmpty()) {
            throw new ServiceException("E-mail ou senha inválidos.");
        }

        try (Connection conexao = database.getConnection()) {
            Optional<Usuario> encontrado = usuarioDAO.buscarPorEmail(conexao, emailValidado);
            if (encontrado.isEmpty()
                    || !passwordHasher.verificar(senha, encontrado.get().getSenhaHash())) {
                throw new ServiceException("E-mail ou senha inválidos.");
            }

            Usuario usuario = encontrado.get();
            try {
                SecretKey chaveDados = gerenciadorChaves.desbloquear(
                        conexao, usuario.getId(), senha);
                return new SessaoUsuario(semSegredos(usuario), chaveDados);
            } catch (CriptografiaException excecao) {
                throw new ServiceException("Não foi possível desbloquear os dados.", excecao);
            }
        } catch (SQLException excecao) {
            throw new ServiceException("Não foi possível autenticar.", excecao);
        }
    }

    /**
     * Troca a senha mestra, reencapsulando a DEK e atualizando o hash de
     * autenticação na mesma transação.
     */
    public void alterarSenha(SessaoUsuario sessao, String senhaAtual, String novaSenha) {
        if (sessao == null || !sessao.isAtiva()) {
            throw new ServiceException("Sessão inválida ou encerrada.");
        }
        if (senhaAtual == null || senhaAtual.isEmpty()) {
            throw new ServiceException("A senha atual é obrigatória.");
        }
        Validacoes.senha(novaSenha);

        try (Connection conexao = database.getConnection()) {
            conexao.setAutoCommit(false);
            try {
                Usuario usuario = usuarioDAO.buscarPorId(conexao, sessao.getUsuarioId())
                        .orElseThrow(() -> new ServiceException("Usuário não encontrado."));

                if (!passwordHasher.verificar(senhaAtual, usuario.getSenhaHash())) {
                    throw new ServiceException("Senha atual inválida.");
                }

                gerenciadorChaves.alterarSenha(
                        conexao, usuario.getId(), senhaAtual, novaSenha);

                usuario.setSenhaHash(passwordHasher.gerarHash(novaSenha));
                if (!usuarioDAO.atualizar(conexao, usuario)) {
                    throw new ServiceException("Não foi possível atualizar a senha.");
                }

                conexao.commit();
            } catch (ServiceException excecao) {
                conexao.rollback();
                throw excecao;
            } catch (SQLException excecao) {
                conexao.rollback();
                throw new ServiceException("Não foi possível alterar a senha.", excecao);
            }
        } catch (SQLException excecao) {
            throw new ServiceException("Não foi possível alterar a senha.", excecao);
        }
    }

    public void encerrar(SessaoUsuario sessao) {
        if (sessao != null) {
            sessao.encerrar();
        }
    }

    private static Usuario semSegredos(Usuario usuario) {
        return new Usuario(
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                null,
                null,
                usuario.getCriadoEm());
    }
}

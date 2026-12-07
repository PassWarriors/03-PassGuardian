package br.com.passwarriors.passguardian.controle;

import java.security.GeneralSecurityException;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;

import javax.crypto.SecretKey;

import br.com.passwarriors.passguardian.dao.CredencialDAO;
import br.com.passwarriors.passguardian.dao.UsuarioDAO;
import br.com.passwarriors.passguardian.modelo.Credencial;
import br.com.passwarriors.passguardian.modelo.Usuario;
import br.com.passwarriors.passguardian.seguranca.Criptografia;

/**
 * Regras de negócio do PassGuardian: cadastro, login e CRUD de credenciais.
 *
 * <p>A chave AES existe apenas em memória durante a sessão. Ao sair da conta,
 * a referência é descartada.</p>
 */
public class PassGuardianController {

    private final UsuarioDAO usuarioDAO;
    private final CredencialDAO credencialDAO;

    private Usuario usuarioLogado;
    private SecretKey chaveSessao;

    public PassGuardianController(UsuarioDAO usuarioDAO, CredencialDAO credencialDAO) {
        this.usuarioDAO = usuarioDAO;
        this.credencialDAO = credencialDAO;
    }

    public boolean cadastrarUsuario(String nome, String email, String senha)
            throws SQLException, GeneralSecurityException {

        nome = nome == null ? "" : nome.trim();
        email = normalizarEmail(email);

        if (nome.isEmpty() || email.isEmpty() || senha == null || senha.isEmpty()) {
            throw new IllegalArgumentException("Preencha nome, e-mail e senha mestra.");
        }

        if (!email.contains("@") || email.startsWith("@") || email.endsWith("@")) {
            throw new IllegalArgumentException("Informe um e-mail válido.");
        }

        if (senha.length() < 8) {
            throw new IllegalArgumentException("A senha mestra deve ter pelo menos 8 caracteres.");
        }

        if (usuarioDAO.emailExiste(email)) {
            throw new IllegalArgumentException("Já existe uma conta com este e-mail.");
        }

        String saltAutenticacao = Criptografia.gerarSalt();
        String saltCriptografia = Criptografia.gerarSalt();
        String senhaHash = Criptografia.hashSenha(senha, saltAutenticacao);

        Usuario usuario = new Usuario(
                nome,
                email,
                senhaHash,
                saltAutenticacao,
                saltCriptografia
        );

        return usuarioDAO.adicionar(usuario);
    }

    public boolean login(String email, String senha)
            throws SQLException, GeneralSecurityException {

        email = normalizarEmail(email);

        if (email.isEmpty() || senha == null || senha.isEmpty()) {
            return false;
        }

        Usuario usuario = usuarioDAO.buscarPorEmail(email);

        if (usuario == null) {
            return false;
        }

        if (!Criptografia.verificarSenha(
                senha,
                usuario.getSaltAutenticacao(),
                usuario.getSenhaHash())) {
            return false;
        }

        this.usuarioLogado = usuario;
        this.chaveSessao = Criptografia.derivarChave(senha, usuario.getSaltCriptografia());

        return true;
    }

    public void logout() {
        usuarioLogado = null;
        chaveSessao = null;
    }

    public String getNomeUsuario() {
        return usuarioLogado == null ? "" : usuarioLogado.getNome();
    }

    public boolean adicionarCredencial(String servico, String login, String senha,
                                       String observacoes)
            throws SQLException, GeneralSecurityException {

        exigirLogin();

        servico = textoObrigatorio(servico, "Informe o serviço.");
        login = textoObrigatorio(login, "Informe o login.");

        if (senha == null || senha.isEmpty()) {
            throw new IllegalArgumentException("Informe a senha.");
        }

        Criptografia.TextoCifrado textoCifrado = Criptografia.cifrar(senha, chaveSessao);

        Credencial credencial = new Credencial(
                usuarioLogado.getId(),
                servico,
                login,
                textoCifrado.texto(),
                textoCifrado.iv(),
                observacoes == null ? "" : observacoes.trim()
        );

        return credencialDAO.adicionar(credencial);
    }

    public List<Credencial> listarCredenciais() throws SQLException {
        exigirLogin();
        return credencialDAO.listarPorUsuario(usuarioLogado.getId());
    }

    public List<Credencial> pesquisarCredenciais(String termo) throws SQLException {
        exigirLogin();

        termo = termo == null ? "" : termo.trim();

        if (termo.isEmpty()) {
            return credencialDAO.listarPorUsuario(usuarioLogado.getId());
        }

        return credencialDAO.buscarPorServico(usuarioLogado.getId(), termo);
    }

    public Credencial buscarCredencial(int id) throws SQLException {
        exigirLogin();
        return credencialDAO.buscarPorId(id, usuarioLogado.getId());
    }

    public boolean atualizarCredencial(int id, String servico, String login,
                                       String novaSenha, String observacoes)
            throws SQLException, GeneralSecurityException {

        exigirLogin();

        Credencial atual = credencialDAO.buscarPorId(id, usuarioLogado.getId());

        if (atual == null) {
            throw new IllegalArgumentException("Credencial não encontrada.");
        }

        if (servico != null && !servico.isBlank()) {
            atual.setServico(servico.trim());
        }

        if (login != null && !login.isBlank()) {
            atual.setLogin(login.trim());
        }

        if (observacoes != null && !observacoes.isBlank()) {
            atual.setObservacoes(observacoes.trim());
        }

        aplicarNovaSenha(atual, novaSenha);

        return credencialDAO.atualizar(atual);
    }

    /**
     * Atualiza a credencial com todos os campos editáveis.
     *
     * <p>Diferente de {@link #atualizarCredencial}, observações em branco
     * limpam o campo. A senha só é alterada quando uma nova senha é
     * informada.</p>
     */
    public boolean atualizarCredencialCompleta(int id, String servico, String login,
                                               String novaSenha, String observacoes)
            throws SQLException, GeneralSecurityException {

        exigirLogin();

        Credencial atual = credencialDAO.buscarPorId(id, usuarioLogado.getId());

        if (atual == null) {
            throw new IllegalArgumentException("Credencial não encontrada.");
        }

        atual.setServico(textoObrigatorio(servico, "Informe o serviço."));
        atual.setLogin(textoObrigatorio(login, "Informe o login."));
        atual.setObservacoes(observacoes == null ? "" : observacoes.trim());
        aplicarNovaSenha(atual, novaSenha);

        return credencialDAO.atualizar(atual);
    }

    private void aplicarNovaSenha(Credencial credencial, String novaSenha)
            throws GeneralSecurityException {

        if (novaSenha != null && !novaSenha.isEmpty()) {
            Criptografia.TextoCifrado textoCifrado = Criptografia.cifrar(novaSenha, chaveSessao);
            credencial.setSenhaCifrada(textoCifrado.texto());
            credencial.setIv(textoCifrado.iv());
        }
    }

    public boolean excluirCredencial(int id) throws SQLException {
        exigirLogin();
        return credencialDAO.excluir(id, usuarioLogado.getId());
    }

    public String revelarSenha(int id) throws SQLException, GeneralSecurityException {
        exigirLogin();

        Credencial credencial = credencialDAO.buscarPorId(id, usuarioLogado.getId());

        if (credencial == null) {
            throw new IllegalArgumentException("Credencial não encontrada.");
        }

        return Criptografia.decifrar(
                credencial.getSenhaCifrada(),
                credencial.getIv(),
                chaveSessao
        );
    }

    private void exigirLogin() {
        if (usuarioLogado == null || chaveSessao == null) {
            throw new IllegalStateException("Nenhum usuário autenticado.");
        }
    }

    private String textoObrigatorio(String valor, String mensagem) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(mensagem);
        }
        return valor.trim();
    }

    private String normalizarEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}

package br.com.passwarriors.passguardian.controle;

import java.security.GeneralSecurityException;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;

import javax.crypto.SecretKey;

import br.com.passwarriors.passguardian.dao.SenhaRepositorio;
import br.com.passwarriors.passguardian.dao.UsuarioRepositorio;
import br.com.passwarriors.passguardian.modelo.Senha;
import br.com.passwarriors.passguardian.modelo.Usuario;
import br.com.passwarriors.passguardian.seguranca.Criptografia;

/**
 * Regras de negócio do PassGuardian: sessão local e CRUD de senhas.
 *
 * <p>A chave AES existe apenas em memória durante a sessão. Ao encerrar,
 * a referência é descartada. O login é responsabilidade de outro sistema;
 * aqui o cofre é aberto diretamente com o perfil local configurado.</p>
 */
public class PassGuardianController {

    private final UsuarioRepositorio usuarioRepositorio;
    private final SenhaRepositorio senhaRepositorio;

    private Usuario usuarioLogado;
    private SecretKey chaveSessao;

    public PassGuardianController(UsuarioRepositorio usuarioRepositorio,
                                  SenhaRepositorio senhaRepositorio) {
        this.usuarioRepositorio = usuarioRepositorio;
        this.senhaRepositorio = senhaRepositorio;
    }

    /**
     * Abre a sessão local sem exibir tela de login.
     *
     * <p>O perfil é localizado pelo e-mail configurado em
     * {@code PASSGUARDIAN_EMAIL}. Se ele ainda não existir, é criado com a
     * senha de {@code PASSGUARDIAN_SENHA}. A senha também é usada para
     * derivar a chave AES da sessão.</p>
     */
    public void abrirSessaoLocal() throws SQLException, GeneralSecurityException {
        String email = normalizarEmail(SessaoLocal.email());
        String senha = SessaoLocal.senha();

        if (email.isEmpty() || senha.isEmpty()) {
            throw new IllegalArgumentException(
                    "Configure PASSGUARDIAN_EMAIL e PASSGUARDIAN_SENHA para abrir o perfil local.");
        }

        Usuario usuario = usuarioRepositorio.buscarPorEmail(email);

        if (usuario == null) {
            usuario = criarPerfilLocal(email, senha);
        }

        if (!Criptografia.verificarSenha(
                senha,
                usuario.getSaltAutenticacao(),
                usuario.getSenhaHash())) {
            throw new IllegalArgumentException(
                    "A senha do perfil local não confere. Verifique PASSGUARDIAN_SENHA.");
        }

        this.usuarioLogado = usuario;
        this.chaveSessao = Criptografia.derivarChave(
                senha,
                usuario.getSaltCriptografia());
    }

    public void encerrarSessao() {
        usuarioLogado = null;
        chaveSessao = null;
    }

    public String getNomeUsuario() {
        return usuarioLogado == null ? "" : usuarioLogado.getNome();
    }

    public boolean adicionarSenha(String servico, String login, String senha,
                                  String observacoes)
            throws SQLException, GeneralSecurityException {

        exigirSessao();

        servico = textoObrigatorio(servico, "Informe o serviço.");
        login = textoObrigatorio(login, "Informe o login.");

        if (senha == null || senha.isEmpty()) {
            throw new IllegalArgumentException("Informe a senha.");
        }

        Criptografia.TextoCifrado textoCifrado = Criptografia.cifrar(senha, chaveSessao);

        Senha registro = new Senha(
                usuarioLogado.getId(),
                servico,
                login,
                textoCifrado.texto(),
                textoCifrado.iv(),
                observacoes == null ? "" : observacoes.trim()
        );

        return senhaRepositorio.adicionar(registro);
    }

    public List<Senha> listarSenhas() throws SQLException {
        exigirSessao();
        return senhaRepositorio.listarPorUsuario(usuarioLogado.getId());
    }

    public List<Senha> pesquisarSenhas(String termo) throws SQLException {
        exigirSessao();

        termo = termo == null ? "" : termo.trim();

        if (termo.isEmpty()) {
            return senhaRepositorio.listarPorUsuario(usuarioLogado.getId());
        }

        return senhaRepositorio.buscarPorServico(usuarioLogado.getId(), termo);
    }

    public Senha buscarSenha(int id) throws SQLException {
        exigirSessao();
        return senhaRepositorio.buscarPorId(id, usuarioLogado.getId());
    }

    public boolean atualizarSenha(int id, String servico, String login,
                                  String novaSenha, String observacoes)
            throws SQLException, GeneralSecurityException {

        exigirSessao();

        Senha atual = senhaRepositorio.buscarPorId(id, usuarioLogado.getId());

        if (atual == null) {
            throw new IllegalArgumentException("Senha não encontrada.");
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

        return senhaRepositorio.atualizar(atual);
    }

    /**
     * Atualiza a senha com todos os campos editáveis.
     *
     * <p>Diferente de {@link #atualizarSenha}, observações em branco
     * limpam o campo. A senha só é alterada quando uma nova senha é
     * informada.</p>
     */
    public boolean atualizarSenhaCompleta(int id, String servico, String login,
                                          String novaSenha, String observacoes)
            throws SQLException, GeneralSecurityException {

        exigirSessao();

        Senha atual = senhaRepositorio.buscarPorId(id, usuarioLogado.getId());

        if (atual == null) {
            throw new IllegalArgumentException("Senha não encontrada.");
        }

        atual.setServico(textoObrigatorio(servico, "Informe o serviço."));
        atual.setLogin(textoObrigatorio(login, "Informe o login."));
        atual.setObservacoes(observacoes == null ? "" : observacoes.trim());
        aplicarNovaSenha(atual, novaSenha);

        return senhaRepositorio.atualizar(atual);
    }

    private void aplicarNovaSenha(Senha senha, String novaSenha)
            throws GeneralSecurityException {

        if (novaSenha != null && !novaSenha.isEmpty()) {
            Criptografia.TextoCifrado textoCifrado = Criptografia.cifrar(novaSenha, chaveSessao);
            senha.setSenhaCifrada(textoCifrado.texto());
            senha.setIv(textoCifrado.iv());
        }
    }

    public boolean excluirSenha(int id) throws SQLException {
        exigirSessao();
        return senhaRepositorio.excluir(id, usuarioLogado.getId());
    }

    public String revelarSenha(int id) throws SQLException, GeneralSecurityException {
        exigirSessao();

        Senha senha = senhaRepositorio.buscarPorId(id, usuarioLogado.getId());

        if (senha == null) {
            throw new IllegalArgumentException("Senha não encontrada.");
        }

        return Criptografia.decifrar(
                senha.getSenhaCifrada(),
                senha.getIv(),
                chaveSessao
        );
    }

    private Usuario criarPerfilLocal(String email, String senha)
            throws SQLException, GeneralSecurityException {

        String saltAutenticacao = Criptografia.gerarSalt();
        String saltCriptografia = Criptografia.gerarSalt();

        Usuario perfil = new Usuario(
                SessaoLocal.nome(),
                email,
                Criptografia.hashSenha(senha, saltAutenticacao),
                saltAutenticacao,
                saltCriptografia
        );

        if (!usuarioRepositorio.adicionar(perfil)) {
            throw new SQLException("Não foi possível criar o perfil local.");
        }

        Usuario criado = usuarioRepositorio.buscarPorEmail(email);

        if (criado == null) {
            throw new SQLException("O perfil local foi criado, mas não pôde ser carregado.");
        }

        return criado;
    }

    private void exigirSessao() {
        if (usuarioLogado == null || chaveSessao == null) {
            throw new IllegalStateException("Nenhuma sessão iniciada.");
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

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

    @FunctionalInterface
    public interface PerguntaUsuario {

        /**
         * Pergunta um texto ao usuário.
         *
         * @param mensagem     texto da pergunta
         * @param valorPadrao  valor sugerido quando a resposta ficar vazia
         * @return resposta digitada, ou {@code null} se o usuário cancelar
         */
        String perguntar(String mensagem, String valorPadrao);
    }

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
        abrirSessaoLocal(SessaoLocal.email(), SessaoLocal.senha(), SessaoLocal.nome());
    }

    /**
     * Abre a sessão local com um perfil já escolhido.
     *
     * <p>A senha continua vindo de {@code PASSGUARDIAN_SENHA} (ou do valor
     * padrão de demonstração).</p>
     */
    public void abrirSessaoLocal(PerfilLocal perfil)
            throws SQLException, GeneralSecurityException {

        if (perfil == null) {
            throw new IllegalArgumentException("Escolha um perfil local.");
        }

        abrirSessaoLocal(perfil.email(), SessaoLocal.senha(), perfil.nome());
    }

    /**
     * Abre a sessão local com e-mail, senha e nome explícitos.
     *
     * @param email e-mail (ou nome de usuário) que identifica o perfil
     * @param senha senha local usada no hash e na derivação da chave AES
     * @param nome  nome exibido na interface
     */
    public void abrirSessaoLocal(String email, String senha, String nome)
            throws SQLException, GeneralSecurityException {

        String emailNormalizado = normalizarEmail(email);

        if (emailNormalizado.isEmpty() || senha == null || senha.isEmpty()) {
            throw new IllegalArgumentException(
                    "Configure PASSGUARDIAN_EMAIL e PASSGUARDIAN_SENHA para abrir o perfil local.");
        }

        Usuario usuario = usuarioRepositorio.buscarPorEmail(emailNormalizado);

        if (usuario == null) {
            usuario = criarPerfilLocal(emailNormalizado, senha, nome);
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

    /**
     * Decide qual perfil usar quando o armazenamento é o arquivo local.
     *
     * <p>Se já existe algum perfil, ele é reaproveitado para não criar um
     * cofre vazio a cada abertura. Quando o arquivo é novo, o usuário
     * escolhe o nome que identificará o perfil.</p>
     */
    public PerfilLocal selecionarPerfilLocal(PerguntaUsuario pergunta)
            throws SQLException {

        if (pergunta == null) {
            throw new IllegalArgumentException("A pergunta do perfil não foi configurada.");
        }

        List<Usuario> perfis = usuarioRepositorio.listarUsuarios();

        if (!perfis.isEmpty()) {
            String emailPreferido = normalizarEmail(SessaoLocal.email());

            Usuario escolhido = perfis.stream()
                    .filter(perfil -> perfil.getEmail().equalsIgnoreCase(emailPreferido))
                    .findFirst()
                    .orElse(perfis.get(0));

            return new PerfilLocal(escolhido.getEmail(), escolhido.getNome());
        }

        String nome = pergunta.perguntar(
                "Escolha um nome de usuário para o cofre local:",
                SessaoLocal.email());

        if (nome == null || nome.trim().isEmpty()) {
            nome = SessaoLocal.email();
        }

        nome = nome.trim();
        return new PerfilLocal(nome, nome);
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

        if (servico != null && !servico.trim().isEmpty()) {
            atual.setServico(servico.trim());
        }

        if (login != null && !login.trim().isEmpty()) {
            atual.setLogin(login.trim());
        }

        if (observacoes != null && !observacoes.trim().isEmpty()) {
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

    /**
     * Substitui a senha por uma senha aleatória do mesmo tamanho.
     *
     * <p>O tamanho é medido sobre a senha original em texto claro, que é
     * decifrada apenas em memória. A nova senha é gravada cifrada e
     * devolvida para que a interface possa mostrá-la ao usuário.</p>
     *
     * @param id identificador da senha no perfil atual
     * @return a nova senha em texto claro, para exibição única
     */
    public String substituirSenhaPorAleatoria(int id)
            throws SQLException, GeneralSecurityException {

        exigirSessao();

        Senha atual = senhaRepositorio.buscarPorId(id, usuarioLogado.getId());

        if (atual == null) {
            throw new IllegalArgumentException("Senha não encontrada.");
        }

        String original = Criptografia.decifrar(
                atual.getSenhaCifrada(),
                atual.getIv(),
                chaveSessao
        );

        String nova = Criptografia.gerarSenhaAleatoria(original.length());
        aplicarNovaSenha(atual, nova);

        if (!senhaRepositorio.atualizar(atual)) {
            throw new SQLException("Não foi possível substituir a senha.");
        }

        return nova;
    }

    private Usuario criarPerfilLocal(String email, String senha, String nome)
            throws SQLException, GeneralSecurityException {

        String saltAutenticacao = Criptografia.gerarSalt();
        String saltCriptografia = Criptografia.gerarSalt();
        String nomeExibicao = nome == null || nome.trim().isEmpty()
                ? SessaoLocal.nome()
                : nome.trim();

        Usuario perfil = new Usuario(
                nomeExibicao,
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
        if (valor == null || valor.trim().isEmpty()) {
            throw new IllegalArgumentException(mensagem);
        }
        return valor.trim();
    }

    private String normalizarEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}

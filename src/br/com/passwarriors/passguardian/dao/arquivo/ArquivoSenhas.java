package br.com.passwarriors.passguardian.dao.arquivo;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFileAttributeView;
import java.nio.file.attribute.PosixFilePermission;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import br.com.passwarriors.passguardian.dao.SenhaRepositorio;
import br.com.passwarriors.passguardian.dao.UsuarioRepositorio;
import br.com.passwarriors.passguardian.modelo.Senha;
import br.com.passwarriors.passguardian.modelo.Usuario;

/**
 * Persistência alternativa em {@code Senhas.txt}.
 *
 * <p>O arquivo funciona como uma pseudo-tabela: cada linha é um registro e
 * os campos de texto são gravados em Base64 para não conflitar com o
 * separador. As senhas continuam cifradas com AES-GCM; o arquivo guarda
 * apenas o texto cifrado e o IV.</p>
 *
 * <p>As operações são sincronizadas e a gravação é atômica. O arquivo é
 * criado com permissão {@code 600} quando o sistema de arquivos suporta
 * POSIX.</p>
 */
public final class ArquivoSenhas implements UsuarioRepositorio, SenhaRepositorio {

    public static final String NOME_ARQUIVO = "Senhas.txt";
    public static final String VARIAVEL_CAMINHO = "PASSGUARDIAN_ARQUIVO";

    private static final int VERSAO = 1;
    private static final String SEPARADOR = "\\|";
    private static final String TIPO_USUARIO = "USUARIO";
    private static final String TIPO_SENHA = "SENHA";
    private static final String TIPO_VERSAO = "PG";

    private static final Base64.Encoder CODIFICADOR = Base64.getEncoder();
    private static final Base64.Decoder DECODIFICADOR = Base64.getDecoder();

    private final Path caminho;

    public ArquivoSenhas(Path caminho) {
        this.caminho = caminho.toAbsolutePath().normalize();
    }

    public static Path caminhoPadrao() {
        String configurado = System.getProperty(VARIAVEL_CAMINHO);

        if (configurado == null || configurado.trim().isEmpty()) {
            configurado = System.getenv(VARIAVEL_CAMINHO);
        }

        return configurado == null || configurado.trim().isEmpty()
                ? Paths.get(NOME_ARQUIVO)
                : Paths.get(configurado);
    }

    public Path getCaminho() {
        return caminho;
    }

    /**
     * Cria o arquivo com o cabeçalho caso ele ainda não exista.
     */
    public synchronized void garantirArquivo() throws SQLException {
        try {
            if (Files.exists(caminho) && !Files.isRegularFile(caminho)) {
                throw new SQLException(
                        "O caminho " + caminho + " existe, mas não é um arquivo.");
            }

            if (!Files.exists(caminho)) {
                Files.createDirectories(caminho.getParent());
                Files.write(
                        caminho,
                        cabecalho().getBytes(StandardCharsets.UTF_8),
                        StandardOpenOption.CREATE_NEW,
                        StandardOpenOption.WRITE
                );
            } else if (Files.size(caminho) == 0) {
                Files.write(
                        caminho,
                        cabecalho().getBytes(StandardCharsets.UTF_8),
                        StandardOpenOption.TRUNCATE_EXISTING,
                        StandardOpenOption.WRITE
                );
            }

            restringirPermissoes(caminho);
        } catch (IOException e) {
            throw falha("criar", e);
        }
    }

    /**
     * Lê o arquivo inteiro para detectar corrupção antes de abrir a sessão.
     */
    public synchronized void validarArquivo() throws SQLException {
        ler();
    }

    @Override
    public synchronized boolean adicionar(Usuario usuario) throws SQLException {
        Estado estado = ler();

        for (Usuario existente : estado.usuarios) {
            if (existente.getEmail().equalsIgnoreCase(usuario.getEmail())) {
                throw new SQLException("Já existe um perfil com o e-mail "
                        + usuario.getEmail() + " no arquivo " + caminho + ".");
            }
        }

        usuario.setId(proximoIdUsuario(estado));
        estado.usuarios.add(usuario);
        gravar(estado);
        return true;
    }

    @Override
    public synchronized boolean adicionar(Senha senha) throws SQLException {
        Estado estado = ler();

        boolean usuarioExiste = estado.usuarios.stream()
                .anyMatch(usuario -> usuario.getId() == senha.getUsuarioId());

        if (!usuarioExiste) {
            throw new SQLException("O usuário " + senha.getUsuarioId()
                    + " não existe no arquivo " + caminho + ".");
        }

        senha.setId(proximoIdSenha(estado));
        estado.senhas.add(senha);
        gravar(estado);
        return true;
    }

    @Override
    public synchronized Usuario buscarPorEmail(String email) throws SQLException {
        if (email == null) {
            return null;
        }

        return ler().usuarios.stream()
                .filter(usuario -> usuario.getEmail().equalsIgnoreCase(email))
                .findFirst()
                .orElse(null);
    }

    @Override
    public synchronized List<Usuario> listarUsuarios() throws SQLException {
        List<Usuario> usuarios = new ArrayList<>(ler().usuarios);
        usuarios.sort(Comparator
                .comparing(Usuario::getNome, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(Usuario::getEmail, String.CASE_INSENSITIVE_ORDER));
        return usuarios;
    }

    @Override
    public synchronized List<Senha> listarPorUsuario(int usuarioId) throws SQLException {
        List<Senha> senhas = ler().senhas.stream()
                .filter(senha -> senha.getUsuarioId() == usuarioId)
                .collect(Collectors.toList());

        return ordenar(senhas);
    }

    @Override
    public synchronized List<Senha> buscarPorServico(int usuarioId, String termo)
            throws SQLException {

        String alvo = normalizar(termo);
        List<Senha> senhas = ler().senhas.stream()
                .filter(senha -> senha.getUsuarioId() == usuarioId)
                .filter(senha -> normalizar(senha.getServico()).contains(alvo))
                .collect(Collectors.toList());

        return ordenar(senhas);
    }

    @Override
    public synchronized Senha buscarPorId(int id, int usuarioId) throws SQLException {
        return ler().senhas.stream()
                .filter(senha -> senha.getId() == id && senha.getUsuarioId() == usuarioId)
                .findFirst()
                .orElse(null);
    }

    @Override
    public synchronized boolean atualizar(Senha senha) throws SQLException {
        Estado estado = ler();

        for (int i = 0; i < estado.senhas.size(); i++) {
            Senha atual = estado.senhas.get(i);

            if (atual.getId() == senha.getId()
                    && atual.getUsuarioId() == senha.getUsuarioId()) {

                estado.senhas.set(i, senha);
                gravar(estado);
                return true;
            }
        }

        return false;
    }

    @Override
    public synchronized boolean excluir(int id, int usuarioId) throws SQLException {
        Estado estado = ler();

        boolean removeu = estado.senhas.removeIf(
                senha -> senha.getId() == id && senha.getUsuarioId() == usuarioId);

        if (removeu) {
            gravar(estado);
        }

        return removeu;
    }

    private Estado ler() throws SQLException {
        garantirArquivo();

        Estado estado = new Estado();
        boolean versaoLida = false;
        int numeroLinha = 0;

        try (BufferedReader leitor = Files.newBufferedReader(
                caminho, StandardCharsets.UTF_8)) {

            String linha;

            while ((linha = leitor.readLine()) != null) {
                numeroLinha++;
                String conteudo = linha.trim();

                if (conteudo.isEmpty() || conteudo.startsWith("#")) {
                    continue;
                }

                String[] campos = conteudo.split(SEPARADOR, -1);

                switch (campos[0]) {
                    case TIPO_VERSAO:
                        if (campos.length != 2) {
                            throw arquivoInvalido(numeroLinha,
                                    "o cabeçalho deve ter dois campos");
                        }

                        if (!String.valueOf(VERSAO).equals(campos[1])) {
                            throw arquivoInvalido(numeroLinha,
                                    "versão " + campos[1] + " não suportada");
                        }

                        if (versaoLida) {
                            throw arquivoInvalido(numeroLinha,
                                    "cabeçalho de versão duplicado");
                        }

                        versaoLida = true;
                        break;
                    case TIPO_USUARIO:
                        estado.usuarios.add(lerUsuario(campos, numeroLinha));
                        break;
                    case TIPO_SENHA:
                        estado.senhas.add(lerSenha(campos, numeroLinha));
                        break;
                    default:
                        throw arquivoInvalido(numeroLinha,
                                "tipo de registro desconhecido: " + campos[0]);
                }
            }
        } catch (IOException e) {
            throw falha("ler", e);
        }

        if (!versaoLida) {
            throw new SQLException("O arquivo " + caminho
                    + " não possui o cabeçalho PG|" + VERSAO + ".");
        }

        validarIntegridade(estado);
        return estado;
    }

    private Usuario lerUsuario(String[] campos, int numeroLinha) throws SQLException {
        if (campos.length != 7) {
            throw arquivoInvalido(numeroLinha,
                    "o registro USUARIO deve ter sete campos");
        }

        return new Usuario(
                inteiro(campos[1], numeroLinha),
                texto(campos[2], numeroLinha),
                texto(campos[3], numeroLinha),
                texto(campos[4], numeroLinha),
                texto(campos[5], numeroLinha),
                texto(campos[6], numeroLinha)
        );
    }

    private Senha lerSenha(String[] campos, int numeroLinha) throws SQLException {
        if (campos.length != 8) {
            throw arquivoInvalido(numeroLinha,
                    "o registro SENHA deve ter oito campos");
        }

        return new Senha(
                inteiro(campos[1], numeroLinha),
                inteiro(campos[2], numeroLinha),
                texto(campos[3], numeroLinha),
                texto(campos[4], numeroLinha),
                texto(campos[5], numeroLinha),
                texto(campos[6], numeroLinha),
                texto(campos[7], numeroLinha)
        );
    }

    private void gravar(Estado estado) throws SQLException {
        List<Usuario> usuarios = new ArrayList<>(estado.usuarios);
        usuarios.sort(Comparator.comparingInt(Usuario::getId));

        List<Senha> senhas = new ArrayList<>(estado.senhas);
        senhas.sort(Comparator.comparingInt(Senha::getId));

        StringBuilder conteudo = new StringBuilder(cabecalho());

        for (Usuario usuario : usuarios) {
            conteudo.append(TIPO_USUARIO).append('|')
                    .append(usuario.getId()).append('|')
                    .append(codificar(usuario.getNome())).append('|')
                    .append(codificar(usuario.getEmail())).append('|')
                    .append(codificar(usuario.getSenhaHash())).append('|')
                    .append(codificar(usuario.getSaltAutenticacao())).append('|')
                    .append(codificar(usuario.getSaltCriptografia())).append('\n');
        }

        for (Senha senha : senhas) {
            conteudo.append(TIPO_SENHA).append('|')
                    .append(senha.getId()).append('|')
                    .append(senha.getUsuarioId()).append('|')
                    .append(codificar(senha.getServico())).append('|')
                    .append(codificar(senha.getLogin())).append('|')
                    .append(codificar(senha.getSenhaCifrada())).append('|')
                    .append(codificar(senha.getIv())).append('|')
                    .append(codificar(senha.getObservacoes())).append('\n');
        }

        Path temporario = caminho.resolveSibling(
                caminho.getFileName().toString() + ".tmp");

        try {
            Files.write(
                    temporario,
                    conteudo.toString().getBytes(StandardCharsets.UTF_8),
                    StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING,
                    StandardOpenOption.WRITE
            );
            restringirPermissoes(temporario);

            try {
                Files.move(temporario, caminho,
                        StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporario, caminho,
                        StandardCopyOption.REPLACE_EXISTING);
            }

            restringirPermissoes(caminho);
        } catch (IOException e) {
            try {
                Files.deleteIfExists(temporario);
            } catch (IOException ignorada) {
                // O arquivo definitivo permanece intacto.
            }

            throw falha("gravar", e);
        }
    }

    private void validarIntegridade(Estado estado) throws SQLException {
        Set<Integer> idsUsuarios = new HashSet<>();
        Set<String> emails = new HashSet<>();

        for (Usuario usuario : estado.usuarios) {
            if (!idsUsuarios.add(usuario.getId())) {
                throw arquivoInvalido("o ID de usuário " + usuario.getId()
                        + " está duplicado");
            }

            if (!emails.add(usuario.getEmail().toLowerCase(Locale.ROOT))) {
                throw arquivoInvalido("o e-mail " + usuario.getEmail()
                        + " está duplicado");
            }
        }

        Set<Integer> idsSenhas = new HashSet<>();

        for (Senha senha : estado.senhas) {
            if (!idsSenhas.add(senha.getId())) {
                throw arquivoInvalido("o ID de senha " + senha.getId()
                        + " está duplicado");
            }

            if (!idsUsuarios.contains(senha.getUsuarioId())) {
                throw arquivoInvalido("a senha " + senha.getId()
                        + " aponta para o usuário inexistente "
                        + senha.getUsuarioId());
            }
        }
    }

    private List<Senha> ordenar(List<Senha> senhas) {
        List<Senha> ordenadas = new ArrayList<>(senhas);
        ordenadas.sort(
                Comparator.comparing(Senha::getServico,
                        String.CASE_INSENSITIVE_ORDER)
                        .thenComparingInt(Senha::getId)
        );
        return ordenadas;
    }

    private int proximoIdUsuario(Estado estado) {
        return estado.usuarios.stream()
                .mapToInt(Usuario::getId)
                .max()
                .orElse(0) + 1;
    }

    private int proximoIdSenha(Estado estado) {
        return estado.senhas.stream()
                .mapToInt(Senha::getId)
                .max()
                .orElse(0) + 1;
    }

    private int inteiro(String valor, int numeroLinha) throws SQLException {
        try {
            return Integer.parseInt(valor);
        } catch (NumberFormatException e) {
            throw arquivoInvalido(numeroLinha,
                    "o valor \"" + valor + "\" não é um número inteiro");
        }
    }

    private String texto(String valor, int numeroLinha) throws SQLException {
        try {
            return new String(DECODIFICADOR.decode(valor), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            throw arquivoInvalido(numeroLinha,
                    "o campo \"" + valor + "\" não está em Base64 válido");
        }
    }

    private static String codificar(String valor) {
        String texto = valor == null ? "" : valor;
        return CODIFICADOR.encodeToString(texto.getBytes(StandardCharsets.UTF_8));
    }

    private static String normalizar(String valor) {
        return valor == null ? "" : valor.toLowerCase(Locale.ROOT);
    }

    private static String cabecalho() {
        return "# PassGuardian - cofre local (pseudo-tabela)\n"
                + "# Versao: 1\n"
                + "# TIPO|campos. Textos em Base64 (UTF-8).\n"
                + "# USUARIO|id|nome|email|senhaHash|saltAutenticacao|saltCriptografia\n"
                + "# SENHA|id|usuarioId|servico|login|senhaCifrada|iv|observacoes\n"
                + "# Nao edite este arquivo enquanto o PassGuardian estiver aberto.\n"
                + "PG|1\n";
    }

    private void restringirPermissoes(Path alvo) {
        try {
            if (!Files.getFileStore(alvo)
                    .supportsFileAttributeView(PosixFileAttributeView.class)) {
                return;
            }

            Files.setPosixFilePermissions(alvo, EnumSet.of(
                    PosixFilePermission.OWNER_READ,
                    PosixFilePermission.OWNER_WRITE
            ));
        } catch (IOException | UnsupportedOperationException ignorada) {
            // Em sistemas sem POSIX, mantém as permissões padrão.
        }
    }

    private SQLException falha(String acao, IOException causa) {
        return new SQLException("Não foi possível " + acao + " o arquivo "
                + caminho + ": " + causa.getMessage(), causa);
    }

    private SQLException arquivoInvalido(int numeroLinha, String detalhe) {
        return new SQLException("O arquivo " + caminho + " está inválido na linha "
                + numeroLinha + ": " + detalhe + ".");
    }

    private SQLException arquivoInvalido(String detalhe) {
        return new SQLException("O arquivo " + caminho
                + " está inválido: " + detalhe + ".");
    }

    private static final class Estado {

        private final List<Usuario> usuarios = new ArrayList<>();
        private final List<Senha> senhas = new ArrayList<>();
    }
}

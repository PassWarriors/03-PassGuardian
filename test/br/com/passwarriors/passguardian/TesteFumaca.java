package br.com.passwarriors.passguardian;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.util.List;

import javax.crypto.SecretKey;

import br.com.passwarriors.passguardian.conexao.Conexao;
import br.com.passwarriors.passguardian.controle.PerfilLocal;
import br.com.passwarriors.passguardian.dao.arquivo.ArquivoSenhas;
import br.com.passwarriors.passguardian.modelo.Senha;
import br.com.passwarriors.passguardian.modelo.Usuario;
import br.com.passwarriors.passguardian.persistencia.InicializacaoPersistencia;
import br.com.passwarriors.passguardian.seguranca.Criptografia;

/**
 * Teste de fumaça sem dependências externas.
 *
 * <p>Valida a criptografia, a persistência em {@code Senhas.txt} e a
 * inicialização no modo arquivo. Pode ser executado com Java 8.</p>
 */
public final class TesteFumaca {

    private static int verificacoes;

    private TesteFumaca() {
    }

    public static void main(String[] args) throws Exception {
        testarCriptografia();
        testarArquivo();
        testarInicializacao();
        testarVersaoMySQL();
        testarPerfilLocal();

        System.out.println("OK: " + verificacoes + " verificações passaram.");
    }

    private static void testarCriptografia() throws GeneralSecurityException {
        String salt = Criptografia.gerarSalt();
        String hash = Criptografia.hashSenha("toor", salt);

        checar(Criptografia.verificarSenha("toor", salt, hash), "hash correto");
        checar(!Criptografia.verificarSenha("errada", salt, hash), "hash incorreto");

        SecretKey chave = Criptografia.derivarChave("toor", salt);
        Criptografia.TextoCifrado cifrado = Criptografia.cifrar("senha secreta ção", chave);
        String claro = Criptografia.decifrar(cifrado.texto(), cifrado.iv(), chave);

        checar("senha secreta ção".equals(claro), "cifra e decifra AES-GCM");
        checar(Criptografia.gerarSenhaAleatoria(20).length() == 20, "senha aleatória");
    }

    private static void testarArquivo() throws Exception {
        Path diretorio = Files.createTempDirectory("pg-teste");
        Path caminho = diretorio.resolve("Senhas.txt");

        try {
            ArquivoSenhas arquivo = new ArquivoSenhas(caminho);
            arquivo.garantirArquivo();
            arquivo.validarArquivo();

            String saltAutenticacao = Criptografia.gerarSalt();
            String saltCriptografia = Criptografia.gerarSalt();

            Usuario usuario = new Usuario(
                    "Perfil teste",
                    "teste@local",
                    Criptografia.hashSenha("toor", saltAutenticacao),
                    saltAutenticacao,
                    saltCriptografia
            );

            checar(arquivo.adicionar(usuario), "adiciona usuário");
            checar(usuario.getId() == 1, "ID do usuário");
            checar(arquivo.buscarPorEmail("TESTE@local") != null, "busca usuário");
            checar(arquivo.listarUsuarios().size() == 1, "lista usuários");

            SecretKey chave = Criptografia.derivarChave("toor", saltCriptografia);
            Criptografia.TextoCifrado cifrado = Criptografia.cifrar("minhaSenha1!", chave);

            Senha senha = new Senha(
                    usuario.getId(),
                    "GitHub",
                    "julio",
                    cifrado.texto(),
                    cifrado.iv(),
                    "observação"
            );

            checar(arquivo.adicionar(senha), "adiciona senha");
            checar(senha.getId() == 1, "ID da senha");

            List<Senha> senhas = arquivo.listarPorUsuario(usuario.getId());
            checar(senhas.size() == 1, "lista senhas");
            checar(arquivo.buscarPorServico(usuario.getId(), "git").size() == 1,
                    "busca senha");

            String decifrada = Criptografia.decifrar(
                    senhas.get(0).getSenhaCifrada(),
                    senhas.get(0).getIv(),
                    chave
            );
            checar("minhaSenha1!".equals(decifrada), "senha persistida decifra");

            senha.setObservacoes("alterada");
            checar(arquivo.atualizar(senha), "atualiza senha");
            checar("alterada".equals(
                    arquivo.buscarPorId(senha.getId(), usuario.getId()).getObservacoes()),
                    "observação atualizada");

            checar(arquivo.excluir(senha.getId(), usuario.getId()), "exclui senha");
            checar(arquivo.listarPorUsuario(usuario.getId()).isEmpty(),
                    "lista vazia após exclusão");

            String conteudo = new String(
                    Files.readAllBytes(caminho), StandardCharsets.UTF_8);
            checar(conteudo.startsWith("# PassGuardian"), "cabeçalho do arquivo");
            checar(conteudo.contains("PG|1"), "versão do arquivo");
        } finally {
            Files.deleteIfExists(caminho);
            Files.deleteIfExists(diretorio);
        }
    }

    private static void testarInicializacao() throws Exception {
        Path diretorio = Files.createTempDirectory("pg-teste-init");
        Path caminho = diretorio.resolve("Senhas.txt");
        System.setProperty(ArquivoSenhas.VARIAVEL_CAMINHO, caminho.toString());

        try {
            InicializacaoPersistencia.Resultado resultado =
                    InicializacaoPersistencia.preparar(
                            new Conexao(), mensagem -> false, false);

            checar(resultado.modo() == InicializacaoPersistencia.Modo.ARQUIVO,
                    "modo arquivo");
            checar(resultado.usarArquivo(), "usarArquivo");
            checar(resultado.usuarios() != null, "repositório de usuários");
            checar(resultado.senhas() != null, "repositório de senhas");
            checar(resultado.aviso() != null
                    && resultado.aviso().contains("Senhas.txt"), "aviso do arquivo");
        } finally {
            System.clearProperty(ArquivoSenhas.VARIAVEL_CAMINHO);
            Files.deleteIfExists(caminho);
            Files.deleteIfExists(diretorio);
        }
    }

    private static void testarVersaoMySQL() {
        checar(InicializacaoPersistencia.versaoSuportada("8.0.36"), "MySQL 8.0");
        checar(InicializacaoPersistencia.versaoSuportada("8.4.0"), "MySQL 8.4");
        checar(!InicializacaoPersistencia.versaoSuportada("5.7.44"), "MySQL 5.7 recusado");
        checar(!InicializacaoPersistencia.versaoSuportada(null), "versão nula recusada");
    }

    private static void testarPerfilLocal() {
        PerfilLocal perfil = new PerfilLocal("a@b", "Nome");

        checar("a@b".equals(perfil.email()), "PerfilLocal.email");
        checar("Nome".equals(perfil.nome()), "PerfilLocal.nome");
    }

    private static void checar(boolean condicao, String descricao) {
        if (!condicao) {
            throw new AssertionError("Falhou: " + descricao);
        }

        verificacoes++;
        System.out.println("  ok: " + descricao);
    }
}

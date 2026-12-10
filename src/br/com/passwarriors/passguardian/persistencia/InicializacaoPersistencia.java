package br.com.passwarriors.passguardian.persistencia;

import java.nio.file.Files;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.SQLException;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import br.com.passwarriors.passguardian.conexao.Conexao;
import br.com.passwarriors.passguardian.conexao.InicializadorBanco;
import br.com.passwarriors.passguardian.dao.SenhaDAO;
import br.com.passwarriors.passguardian.dao.SenhaRepositorio;
import br.com.passwarriors.passguardian.dao.UsuarioDAO;
import br.com.passwarriors.passguardian.dao.UsuarioRepositorio;
import br.com.passwarriors.passguardian.dao.arquivo.ArquivoSenhas;

/**
 * Decide onde o PassGuardian vai guardar os dados.
 *
 * <p>A interface pergunta ao usuário se ele quer tentar o MySQL. Quando a
 * conexão é autorizada, verifica se o servidor está disponível e na versão mínima.
 * Quando o banco ou as tabelas não existem, pede autorização para criá-los.
 * Se o usuário recusar a conexão ou a criação, o MySQL não estiver
 * disponível ou for incompatível, o programa passa a usar o arquivo
 * {@code Senhas.txt}.</p>
 */
public final class InicializacaoPersistencia {

    public static final String VERSAO_MINIMA_MYSQL = "8.0";

    private static final Pattern VERSAO = Pattern.compile("(\\d+)\\.(\\d+)");

    private InicializacaoPersistencia() {
    }

    @FunctionalInterface
    public interface Confirmador {

        boolean confirmar(String mensagem);
    }

    public enum Modo {
        MYSQL,
        ARQUIVO
    }

    public static final class Resultado {

        private final Modo modo;
        private final UsuarioRepositorio usuarios;
        private final SenhaRepositorio senhas;
        private final String aviso;

        public Resultado(Modo modo,
                         UsuarioRepositorio usuarios,
                         SenhaRepositorio senhas,
                         String aviso) {
            this.modo = Objects.requireNonNull(modo, "modo");
            this.usuarios = Objects.requireNonNull(usuarios, "usuarios");
            this.senhas = Objects.requireNonNull(senhas, "senhas");
            this.aviso = aviso;
        }

        public Modo modo() {
            return modo;
        }

        public UsuarioRepositorio usuarios() {
            return usuarios;
        }

        public SenhaRepositorio senhas() {
            return senhas;
        }

        public String aviso() {
            return aviso;
        }

        public boolean usarArquivo() {
            return modo == Modo.ARQUIVO;
        }
    }

    /**
     * Prepara o armazenamento tentando o MySQL primeiro.
     *
     * <p>Mantido para chamadas antigas. Use a sobrecarga com
     * {@code tentarMySQL} quando a interface já tiver perguntado ao
     * usuário se ele quer conectar ao banco.</p>
     */
    public static Resultado preparar(Conexao conexao, Confirmador confirmador)
            throws SQLException {

        return preparar(conexao, confirmador, true);
    }

    /**
     * Prepara o armazenamento e devolve os repositórios prontos.
     *
     * @param conexao conexão configurada com o MySQL
     * @param confirmador callback que pergunta ao usuário se pode criar o
     *                    banco ou as tabelas ausentes
     * @param tentarMySQL quando {@code false}, nem tenta a conexão e usa
     *                    diretamente o arquivo {@code Senhas.txt}
     */
    public static Resultado preparar(Conexao conexao,
                                     Confirmador confirmador,
                                     boolean tentarMySQL)
            throws SQLException {

        Objects.requireNonNull(conexao, "conexao");
        Objects.requireNonNull(confirmador, "confirmador");

        if (!tentarMySQL) {
            return criarModoArquivo(
                    "A conexão com o MySQL não foi realizada.");
        }

        String problema = verificarMySQL(conexao);

        if (problema != null) {
            return criarModoArquivo(problema);
        }

        InicializadorBanco inicializador = new InicializadorBanco(conexao);
        boolean bancoExiste;
        boolean tabelasExistem = false;
        boolean tabelaAntiga = false;

        try {
            bancoExiste = inicializador.bancoExiste();

            if (bancoExiste) {
                tabelasExistem = inicializador.tabelasExistem();

                if (!tabelasExistem) {
                    tabelaAntiga = inicializador.tabelaAntigaExiste();
                }
            }
        } catch (SQLException e) {
            return criarModoArquivo("Não foi possível inspecionar o banco "
                    + Conexao.NOME_BANCO + ".\n\nDetalhe: " + e.getMessage());
        }

        if (!bancoExiste || !tabelasExistem) {
            String mensagem = mensagemPreparacao(
                    bancoExiste, tabelasExistem, tabelaAntiga);

            if (!confirmador.confirmar(mensagem)) {
                return criarModoArquivo("A criação do banco ou das tabelas "
                        + "não foi autorizada.");
            }

            try {
                if (!bancoExiste) {
                    inicializador.criarBanco();
                }

                if (!tabelasExistem) {
                    if (tabelaAntiga) {
                        inicializador.migrarTabelaAntiga();
                    }

                    if (!inicializador.tabelasExistem()) {
                        inicializador.criarTabelas();
                    }
                }

                if (!inicializador.tabelasExistem()) {
                    throw new SQLException(
                            "As tabelas não foram criadas no MySQL.");
                }
            } catch (SQLException e) {
                return criarModoArquivo("Não foi possível preparar o MySQL "
                        + "para o PassGuardian.\n\nDetalhe: " + e.getMessage());
            }
        }

        return new Resultado(
                Modo.MYSQL,
                new UsuarioDAO(conexao),
                new SenhaDAO(conexao),
                null
        );
    }

    /**
     * Confere produto e versão do servidor MySQL.
     *
     * @return {@code null} se o servidor é compatível, ou uma mensagem
     *         explicando o problema
     */
    private static String verificarMySQL(Conexao conexao) {
        try (Connection conn = conexao.getConexaoServidor()) {
            DatabaseMetaData meta = conn.getMetaData();
            String produto = meta.getDatabaseProductName();
            String versao = meta.getDatabaseProductVersion();

            if (produto == null
                    || !produto.toLowerCase(Locale.ROOT).contains("mysql")) {

                return "O servidor em " + conexao.getEndereco()
                        + " respondeu como "
                        + (produto == null ? "desconhecido" : produto) + ".\n"
                        + "O PassGuardian requer MySQL "
                        + VERSAO_MINIMA_MYSQL + " ou superior.";
            }

            if (!versaoSuportada(versao)) {
                return "O MySQL em " + conexao.getEndereco()
                        + " está na versão " + versao + ".\n"
                        + "O PassGuardian requer MySQL "
                        + VERSAO_MINIMA_MYSQL + " ou superior.";
            }

            System.out.println("MySQL " + versao
                    + " compatível com o PassGuardian.");
            return null;
        } catch (SQLException e) {
            return "Não foi possível conectar ao MySQL em "
                    + conexao.getEndereco() + ".\n\nDetalhe: " + e.getMessage();
        }
    }

    /**
     * Aceita MySQL 8.0 ou superior. O produto é conferido separadamente
     * para não confundir MySQL com MariaDB.
     */
    public static boolean versaoSuportada(String versao) {
        if (versao == null) {
            return false;
        }

        Matcher matcher = VERSAO.matcher(versao);

        if (!matcher.find()) {
            return false;
        }

        try {
            return Integer.parseInt(matcher.group(1)) >= 8;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private static String mensagemPreparacao(boolean bancoExiste,
                                             boolean tabelasExistem,
                                             boolean tabelaAntiga) {

        StringBuilder mensagem = new StringBuilder();
        mensagem.append("O PassGuardian usa MySQL ")
                .append(VERSAO_MINIMA_MYSQL)
                .append(" ou superior.\n\nSituação encontrada:\n");

        if (bancoExiste) {
            mensagem.append("- Banco ")
                    .append(Conexao.NOME_BANCO)
                    .append(": encontrado\n");

            if (tabelasExistem) {
                mensagem.append("- Tabelas tbUsuario e tbSenha: encontradas\n");
            } else if (tabelaAntiga) {
                mensagem.append("- Tabela antiga tbCredencial: encontrada\n")
                        .append("  Ela será renomeada para tbSenha, ")
                        .append("preservando os dados.\n");
            } else {
                mensagem.append("- Tabelas tbUsuario e tbSenha: não existem\n");
            }
        } else {
            mensagem.append("- Banco ")
                    .append(Conexao.NOME_BANCO)
                    .append(": não existe\n")
                    .append("- Tabelas: serão criadas junto com o banco\n");
        }

        mensagem.append("\nDeseja criar ou ajustar o armazenamento MySQL agora?");
        return mensagem.toString();
    }

    private static Resultado criarModoArquivo(String motivo) throws SQLException {
        ArquivoSenhas arquivo = new ArquivoSenhas(ArquivoSenhas.caminhoPadrao());
        boolean existia = Files.exists(arquivo.getCaminho());

        arquivo.garantirArquivo();
        arquivo.validarArquivo();

        String acao = existia
                ? "será usado o arquivo"
                : "será criado um arquivo";
        String aviso = motivo.trim()
                + "\n\nPara um bom funcionamento, " + acao + " chamado "
                + ArquivoSenhas.NOME_ARQUIVO
                + ", onde os dados serão guardados como uma pseudo-tabela."
                + "\n\nArquivo: " + arquivo.getCaminho()
                + "\nAs senhas continuam cifradas com AES-256-GCM.";

        return new Resultado(Modo.ARQUIVO, arquivo, arquivo, aviso);
    }
}

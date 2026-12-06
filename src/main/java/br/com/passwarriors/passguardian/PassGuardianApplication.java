package br.com.passwarriors.passguardian;

import br.com.passwarriors.passguardian.config.DatabaseConfig;
import br.com.passwarriors.passguardian.controller.AutenticacaoController;
import br.com.passwarriors.passguardian.controller.CategoriaController;
import br.com.passwarriors.passguardian.controller.CofreController;
import br.com.passwarriors.passguardian.controller.CredencialController;
import br.com.passwarriors.passguardian.controller.FerramentasSenhaController;
import br.com.passwarriors.passguardian.dao.CategoriaDAO;
import br.com.passwarriors.passguardian.dao.ChaveUsuarioDAO;
import br.com.passwarriors.passguardian.dao.CofreDAO;
import br.com.passwarriors.passguardian.dao.CredencialDAO;
import br.com.passwarriors.passguardian.dao.UsuarioDAO;
import br.com.passwarriors.passguardian.database.DatabaseConnection;
import br.com.passwarriors.passguardian.integration.hibp.HibpClient;
import br.com.passwarriors.passguardian.security.crypto.AesGcmCipher;
import br.com.passwarriors.passguardian.security.crypto.GerenciadorChaves;
import br.com.passwarriors.passguardian.security.hashing.PasswordHasher;
import br.com.passwarriors.passguardian.service.AutenticacaoService;
import br.com.passwarriors.passguardian.service.CategoriaService;
import br.com.passwarriors.passguardian.service.CofreService;
import br.com.passwarriors.passguardian.service.CredencialService;
import br.com.passwarriors.passguardian.service.FerramentasSenhaService;
import br.com.passwarriors.passguardian.ui.console.ConsoleView;
import br.com.passwarriors.passguardian.ui.console.EntradaConsole;
import br.com.passwarriors.passguardian.ui.console.PassGuardianConsole;
import br.com.passwarriors.passguardian.ui.console.Terminal;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * Ponto de entrada do PASSGUARDIAN.
 *
 * <p>A injeção de dependências é manual e por construtor. Nenhuma conexão é
 * compartilhada globalmente; os serviços abrem e fecham suas conexões.</p>
 *
 * <p>A interface é exclusivamente de terminal. Nenhum toolkit gráfico é
 * carregado.</p>
 */
public final class PassGuardianApplication {

    private PassGuardianApplication() {
    }

    public static void main(String[] args) {
        Terminal terminal = Terminal.criar(args);

        if (contem(args, "--help") || contem(args, "-h")) {
            new ConsoleView(terminal).ajuda();
            return;
        }

        DatabaseConfig config;
        try {
            config = DatabaseConfig.fromEnvironment();
        } catch (IllegalStateException excecao) {
            new ConsoleView(terminal).falhaInicial(excecao.getMessage()
                    + "\n\nDefina PASSGUARDIAN_DB_URL, PASSGUARDIAN_DB_USER e "
                    + "PASSGUARDIAN_DB_PASSWORD. Consulte .env.example.");
            return;
        }

        DatabaseConnection database = new DatabaseConnection(config);
        if (!validarConexao(database, terminal)) {
            return;
        }

        UsuarioDAO usuarioDAO = new UsuarioDAO();
        CofreDAO cofreDAO = new CofreDAO();
        CategoriaDAO categoriaDAO = new CategoriaDAO();
        CredencialDAO credencialDAO = new CredencialDAO();
        ChaveUsuarioDAO chaveUsuarioDAO = new ChaveUsuarioDAO();

        PasswordHasher passwordHasher = new PasswordHasher();
        AesGcmCipher aes = new AesGcmCipher();
        GerenciadorChaves gerenciadorChaves = new GerenciadorChaves(chaveUsuarioDAO, aes);
        HibpClient hibpClient = new HibpClient();

        AutenticacaoService autenticacaoService = new AutenticacaoService(
                database, usuarioDAO, passwordHasher, gerenciadorChaves);
        CofreService cofreService = new CofreService(
                database, cofreDAO, credencialDAO);
        CategoriaService categoriaService = new CategoriaService(
                database, categoriaDAO, credencialDAO);
        CredencialService credencialService = new CredencialService(
                database, credencialDAO, cofreDAO, categoriaDAO, aes, hibpClient);
        FerramentasSenhaService ferramentasSenhaService = new FerramentasSenhaService();

        AutenticacaoController autenticacaoController =
                new AutenticacaoController(autenticacaoService);
        CofreController cofreController = new CofreController(cofreService);
        CategoriaController categoriaController = new CategoriaController(categoriaService);
        CredencialController credencialController =
                new CredencialController(credencialService);
        FerramentasSenhaController ferramentasSenhaController =
                new FerramentasSenhaController(ferramentasSenhaService);

        EntradaConsole entrada = new EntradaConsole(terminal);
        ConsoleView view = new ConsoleView(terminal);

        new PassGuardianConsole(
                terminal,
                entrada,
                view,
                autenticacaoController,
                cofreController,
                categoriaController,
                credencialController,
                ferramentasSenhaController).executar();
    }

    private static boolean contem(String[] argumentos, String procurado) {
        if (argumentos == null) {
            return false;
        }
        for (String argumento : argumentos) {
            if (procurado.equals(argumento)) {
                return true;
            }
        }
        return false;
    }

    private static boolean validarConexao(DatabaseConnection database, Terminal terminal) {
        ConsoleView view = new ConsoleView(terminal);
        try (Connection conexao = database.getConnection()) {
            if (!conexao.isValid(3)) {
                view.falhaInicial("A conexão com o banco não respondeu.");
                return false;
            }
            return true;
        } catch (SQLException excecao) {
            view.falhaInicial("Não foi possível conectar ao banco de dados.\n"
                    + "Verifique as variáveis de ambiente e se o MySQL está ativo.");
            return false;
        }
    }
}

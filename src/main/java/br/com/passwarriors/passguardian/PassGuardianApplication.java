package br.com.passwarriors.passguardian;

import br.com.passwarriors.passguardian.config.DatabaseConfig;
import br.com.passwarriors.passguardian.controller.AutenticacaoController;
import br.com.passwarriors.passguardian.controller.CategoriaController;
import br.com.passwarriors.passguardian.controller.CofreController;
import br.com.passwarriors.passguardian.controller.CredencialController;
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
import br.com.passwarriors.passguardian.ui.screens.LoginFrame;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Ponto de entrada do PASSGUARDIAN.
 *
 * <p>A injeção de dependências é manual e por construtor. Nenhuma conexão é
 * compartilhada globalmente; os serviços abrem e fecham suas conexões.</p>
 */
public final class PassGuardianApplication {

    private PassGuardianApplication() {
    }

    public static void main(String[] args) {
        configurarInterface();

        DatabaseConfig config;
        try {
            config = DatabaseConfig.fromEnvironment();
        } catch (IllegalStateException excecao) {
            mostrarFalhaInicial(excecao.getMessage()
                    + "\n\nDefina PASSGUARDIAN_DB_URL, PASSGUARDIAN_DB_USER e "
                    + "PASSGUARDIAN_DB_PASSWORD. Consulte .env.example.");
            return;
        }

        DatabaseConnection database = new DatabaseConnection(config);
        if (!validarConexao(database)) {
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

        AutenticacaoController autenticacaoController =
                new AutenticacaoController(autenticacaoService);
        CofreController cofreController = new CofreController(cofreService);
        CategoriaController categoriaController = new CategoriaController(categoriaService);
        CredencialController credencialController =
                new CredencialController(credencialService);

        SwingUtilities.invokeLater(() -> new LoginFrame(
                autenticacaoController,
                cofreController,
                categoriaController,
                credencialController).setVisible(true));
    }

    private static void configurarInterface() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception excecao) {
            // Mantém o look and feel padrão da JVM.
        }
    }

    private static boolean validarConexao(DatabaseConnection database) {
        try (Connection conexao = database.getConnection()) {
            if (!conexao.isValid(3)) {
                mostrarFalhaInicial("A conexão com o banco não respondeu.");
                return false;
            }
            return true;
        } catch (SQLException excecao) {
            mostrarFalhaInicial("Não foi possível conectar ao banco de dados.\n"
                    + "Verifique as variáveis de ambiente e se o MySQL está ativo.");
            return false;
        }
    }

    private static void mostrarFalhaInicial(String mensagem) {
        JOptionPane.showMessageDialog(null, mensagem,
                "PASSGUARDIAN — Falha na inicialização", JOptionPane.ERROR_MESSAGE);
    }
}

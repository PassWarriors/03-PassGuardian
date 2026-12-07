package br.com.passwarriors.passguardian.principal;

import java.sql.SQLException;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import br.com.passwarriors.passguardian.conexao.Conexao;
import br.com.passwarriors.passguardian.conexao.InicializadorBanco;
import br.com.passwarriors.passguardian.controle.PassGuardianController;
import br.com.passwarriors.passguardian.dao.CredencialDAO;
import br.com.passwarriors.passguardian.dao.UsuarioDAO;
import br.com.passwarriors.passguardian.visao.swing.EstiloSwing;
import br.com.passwarriors.passguardian.visao.swing.JanelaPrincipal;

/**
 * Ponto de entrada da interface Swing do PassGuardian.
 */
public final class PrincipalSwing {

    private PrincipalSwing() {
    }

    public static void main(String[] args) {
        EstiloSwing.aplicar();
        SwingUtilities.invokeLater(PrincipalSwing::iniciar);
    }

    private static void iniciar() {
        try {
            Conexao conexao = new Conexao();
            InicializadorBanco inicializador = new InicializadorBanco(conexao);

            if (!garantirBanco(inicializador)) {
                System.exit(0);
                return;
            }

            if (!garantirTabelas(inicializador)) {
                System.exit(0);
                return;
            }

            PassGuardianController controller = new PassGuardianController(
                    new UsuarioDAO(conexao),
                    new CredencialDAO(conexao)
            );

            JanelaPrincipal janela = new JanelaPrincipal(controller);
            janela.setVisible(true);
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(
                    null,
                    "Não foi possível conectar ao MySQL em 127.0.0.1:3307.\n\n"
                    + "Inicie o banco isolado com:\n"
                    + "./scripts/mysql-isolado.sh start\n\n"
                    + "Detalhe: " + e.getMessage(),
                    "PassGuardian",
                    JOptionPane.ERROR_MESSAGE
            );
            System.exit(1);
        }
    }

    private static boolean garantirBanco(InicializadorBanco inicializador)
            throws SQLException {

        if (inicializador.bancoExiste()) {
            return true;
        }

        boolean criar = EstiloSwing.confirmar(
                null,
                "O banco de dados dbPassGuardian não existe.\n"
                + "Deseja criá-lo agora?",
                "Primeira execução"
        );

        if (!criar) {
            EstiloSwing.info(null, "Inicialização cancelada.");
            return false;
        }

        return inicializador.prepararBanco(true);
    }

    private static boolean garantirTabelas(InicializadorBanco inicializador)
            throws SQLException {

        if (inicializador.tabelasExistem()) {
            return true;
        }

        boolean criar = EstiloSwing.confirmar(
                null,
                "As tabelas tbUsuario e tbCredencial não existem.\n"
                + "Deseja criá-las agora?",
                "Primeira execução"
        );

        if (!criar) {
            EstiloSwing.info(null, "Inicialização cancelada.");
            return false;
        }

        return inicializador.prepararTabelas(true);
    }
}

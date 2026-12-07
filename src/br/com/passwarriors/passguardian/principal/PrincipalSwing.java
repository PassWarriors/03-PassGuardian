package br.com.passwarriors.passguardian.principal;

import java.security.GeneralSecurityException;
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
 *
 * <p>O sistema abre diretamente no cofre; não há tela de login. O perfil
 * local é configurado por variáveis de ambiente e pode ser integrado ao
 * sistema de autenticação externo.</p>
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
            controller.abrirSessaoLocal();

            JanelaPrincipal janela = new JanelaPrincipal(controller);
            janela.setVisible(true);
        } catch (SQLException e) {
            mostrarErroConexao(e);
            System.exit(1);
        } catch (GeneralSecurityException e) {
            JOptionPane.showMessageDialog(
                    null,
                    "Não foi possível preparar a chave do cofre.\n\n"
                    + "Detalhe: " + e.getMessage(),
                    "PassGuardian",
                    JOptionPane.ERROR_MESSAGE
            );
            System.exit(1);
        } catch (IllegalArgumentException e) {
            JOptionPane.showMessageDialog(
                    null,
                    e.getMessage() + "\n\n"
                    + "Perfil padrão: root / toor.\n"
                    + "Configure PASSGUARDIAN_EMAIL, PASSGUARDIAN_SENHA e "
                    + "PASSGUARDIAN_NOME para usar outro perfil local.",
                    "PassGuardian",
                    JOptionPane.ERROR_MESSAGE
            );
            System.exit(1);
        }
    }

    private static void mostrarErroConexao(SQLException e) {
        JOptionPane.showMessageDialog(
                null,
                "Não foi possível conectar ao MySQL em 127.0.0.1:3307.\n\n"
                + "Inicie o banco isolado com:\n"
                + "./scripts/mysql-isolado.sh start\n\n"
                + "Detalhe: " + e.getMessage(),
                "PassGuardian",
                JOptionPane.ERROR_MESSAGE
        );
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

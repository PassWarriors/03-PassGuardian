package br.com.passwarriors.passguardian.principal;

import java.security.GeneralSecurityException;
import java.sql.SQLException;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import br.com.passwarriors.passguardian.conexao.Conexao;
import br.com.passwarriors.passguardian.controle.PassGuardianController;
import br.com.passwarriors.passguardian.persistencia.InicializacaoPersistencia;
import br.com.passwarriors.passguardian.visao.swing.EstiloSwing;
import br.com.passwarriors.passguardian.visao.swing.JanelaPrincipal;

/**
 * Ponto de entrada da interface Swing do PassGuardian.
 *
 * <p>O sistema abre diretamente no cofre; não há tela de login. O perfil
 * local é configurado por variáveis de ambiente e pode ser integrado ao
 * sistema de autenticação externo.</p>
 *
 * <p>Na inicialização, o programa verifica o MySQL. Se o servidor não
 * estiver disponível, for incompatível ou o usuário recusar a criação das
 * tabelas, os dados passam a ser guardados em {@code Senhas.txt}.</p>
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

            InicializacaoPersistencia.Resultado armazenamento =
                    InicializacaoPersistencia.preparar(
                            conexao,
                            mensagem -> EstiloSwing.confirmar(
                                    null, mensagem, "Configuração do MySQL")
                    );

            if (armazenamento.aviso() != null) {
                EstiloSwing.info(null, armazenamento.aviso());
            }

            PassGuardianController controller = new PassGuardianController(
                    armazenamento.usuarios(),
                    armazenamento.senhas()
            );
            controller.abrirSessaoLocal();

            JanelaPrincipal janela = new JanelaPrincipal(controller);
            janela.setVisible(true);
        } catch (SQLException e) {
            mostrarErroArmazenamento(e);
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

    private static void mostrarErroArmazenamento(SQLException e) {
        JOptionPane.showMessageDialog(
                null,
                "Não foi possível preparar o armazenamento local.\n\n"
                + "Detalhe: " + e.getMessage(),
                "PassGuardian",
                JOptionPane.ERROR_MESSAGE
        );
    }
}

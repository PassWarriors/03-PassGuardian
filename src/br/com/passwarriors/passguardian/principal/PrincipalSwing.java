package br.com.passwarriors.passguardian.principal;

import java.security.GeneralSecurityException;
import java.sql.SQLException;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import br.com.passwarriors.passguardian.conexao.Conexao;
import br.com.passwarriors.passguardian.controle.PassGuardianController;
import br.com.passwarriors.passguardian.controle.PerfilLocal;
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
 * <p>Na inicialização, o programa pergunta se deve conectar ao MySQL.
 * Se o usuário recusar, o servidor não estiver disponível, for
 * incompatível ou a criação das tabelas for recusada, os dados passam a
 * ser guardados em {@code Senhas.txt}. No modo arquivo, um perfil novo
 * pede um nome de usuário local.</p>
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

            boolean tentarMySQL = EstiloSwing.confirmar(
                    null,
                    "Deseja conectar ao MySQL agora?\n\n"
                    + "Se você recusar, o PassGuardian usará o arquivo "
                    + "local Senhas.txt.",
                    "Conexão com o banco"
            );

            InicializacaoPersistencia.Resultado armazenamento =
                    InicializacaoPersistencia.preparar(
                            conexao,
                            mensagem -> EstiloSwing.confirmar(
                                    null, mensagem, "Configuração do MySQL"),
                            tentarMySQL
                    );

            if (armazenamento.aviso() != null) {
                EstiloSwing.info(null, armazenamento.aviso());
            }

            PassGuardianController controller = new PassGuardianController(
                    armazenamento.usuarios(),
                    armazenamento.senhas()
            );

            if (armazenamento.usarArquivo()) {
                PerfilLocal perfil = controller.selecionarPerfilLocal(
                        PrincipalSwing::perguntarNomeUsuario);
                controller.abrirSessaoLocal(perfil);
            } else {
                controller.abrirSessaoLocal();
            }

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
                    + "A senha local vem de PASSGUARDIAN_SENHA. No modo "
                    + "Senhas.txt, o nome de usuário escolhido identifica "
                    + "o perfil; no MySQL, use PASSGUARDIAN_EMAIL e "
                    + "PASSGUARDIAN_NOME para outro perfil.",
                    "PassGuardian",
                    JOptionPane.ERROR_MESSAGE
            );
            System.exit(1);
        }
    }

    private static String perguntarNomeUsuario(String mensagem, String valorPadrao) {
        String nome = (String) JOptionPane.showInputDialog(
                null,
                mensagem,
                "PassGuardian",
                JOptionPane.QUESTION_MESSAGE,
                null,
                null,
                valorPadrao
        );

        return nome == null || nome.isBlank() ? valorPadrao : nome.trim();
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

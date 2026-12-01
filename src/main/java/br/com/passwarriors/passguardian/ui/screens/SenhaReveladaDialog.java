package br.com.passwarriors.passguardian.ui.screens;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.util.Arrays;

/**
 * Exibe uma senha revelada sob demanda e permite copiá-la. A área de
 * transferência é limpa após 30 segundos se ainda contiver o mesmo valor.
 */
public final class SenhaReveladaDialog extends JDialog {

    private static final int SEGUNDOS_CLIPBOARD = 30;

    private final JPasswordField campoSenha;
    private final JLabel status = new JLabel(" ");
    private final Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
    private Timer limpeza;

    private SenhaReveladaDialog(Window pai, String tituloCredencial, String senha) {
        super(pai, "Senha — " + tituloCredencial, ModalityType.APPLICATION_MODAL);
        this.campoSenha = new JPasswordField(senha, 24);
        montarInterface();
    }

    public static void mostrar(Component pai, String tituloCredencial, String senha) {
        Window janela = pai == null ? null : SwingUtilities.getWindowAncestor(pai);
        new SenhaReveladaDialog(janela, tituloCredencial, senha).setVisible(true);
    }

    private void montarInterface() {
        campoSenha.setEditable(false);
        campoSenha.setEchoChar('\u2022');
        campoSenha.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));

        JCheckBox mostrar = new JCheckBox("Mostrar senha");
        mostrar.addItemListener(evento ->
                campoSenha.setEchoChar(mostrar.isSelected() ? (char) 0 : '\u2022'));

        JPanel centro = new JPanel(new BorderLayout(8, 8));
        centro.setBorder(BorderFactory.createEmptyBorder(16, 16, 8, 16));
        centro.add(campoSenha, BorderLayout.NORTH);
        centro.add(mostrar, BorderLayout.CENTER);
        centro.add(status, BorderLayout.SOUTH);

        JButton botaoCopiar = new JButton("Copiar");
        botaoCopiar.addActionListener(evento -> copiar());

        JButton botaoFechar = new JButton("Fechar");
        botaoFechar.addActionListener(evento -> dispose());
        getRootPane().setDefaultButton(botaoFechar);

        JPanel botoes = new JPanel();
        botoes.add(botaoCopiar);
        botoes.add(botaoFechar);

        setLayout(new BorderLayout());
        add(centro, BorderLayout.CENTER);
        add(botoes, BorderLayout.SOUTH);

        setPreferredSize(new Dimension(460, 190));
        pack();
        setLocationRelativeTo(getOwner());
        setResizable(false);
    }

    private void copiar() {
        char[] caracteres = campoSenha.getPassword();
        String senha = new String(caracteres);
        Arrays.fill(caracteres, '\0');

        clipboard.setContents(new StringSelection(senha), null);
        status.setText("Copiada. A área de transferência será limpa em "
                + SEGUNDOS_CLIPBOARD + " segundos.");

        if (limpeza != null) {
            limpeza.stop();
        }
        limpeza = new Timer(SEGUNDOS_CLIPBOARD * 1000, evento -> limparClipboard(senha));
        limpeza.setRepeats(false);
        limpeza.start();
    }

    private void limparClipboard(String senhaCopiada) {
        try {
            if (clipboard.isDataFlavorAvailable(DataFlavor.stringFlavor)) {
                Object atual = clipboard.getData(DataFlavor.stringFlavor);
                if (senhaCopiada.equals(atual)) {
                    clipboard.setContents(new StringSelection(""), null);
                    status.setText("Área de transferência limpa.");
                }
            }
        } catch (Exception excecao) {
            status.setText("Não foi possível limpar a área de transferência.");
        }
    }
}

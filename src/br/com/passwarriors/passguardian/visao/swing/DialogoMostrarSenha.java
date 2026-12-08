package br.com.passwarriors.passguardian.visao.swing;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;

import javax.swing.AbstractAction;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.KeyStroke;
import javax.swing.Timer;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;

import br.com.passwarriors.passguardian.modelo.Senha;

/**
 * Diálogo que revela a senha de um registro e permite copiá-la.
 */
@SuppressWarnings({"serial", "this-escape"})
public class DialogoMostrarSenha extends JDialog {

    private static final int SEGUNDOS_CLIPBOARD = 30;

    private final String valorSenha;
    private final String nota;
    private final JPasswordField campoSenha = new JPasswordField();
    private final JCheckBox mostrar = new JCheckBox("Mostrar", true);
    private final JLabel status = new JLabel(" ");
    private final JButton copiar = EstiloSwing.primario("Copiar senha");
    private final JButton fechar = EstiloSwing.secundario("Fechar");
    private final Timer limparClipboard;

    public DialogoMostrarSenha(Window dono, Senha registro, String valorSenha) {
        this(dono, registro, valorSenha, null);
    }

    /**
     * Mostra a senha com uma observação opcional, usada quando ela foi
     * substituída automaticamente.
     */
    public DialogoMostrarSenha(Window dono, Senha registro, String valorSenha,
                               String nota) {
        super(dono, "Senha", ModalityType.APPLICATION_MODAL);
        this.valorSenha = valorSenha;
        this.nota = nota;

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);
        setContentPane(criarConteudo(registro));
        getRootPane().setDefaultButton(copiar);

        campoSenha.setText(valorSenha);
        campoSenha.setEchoChar((char) 0);

        mostrar.addActionListener(e ->
                campoSenha.setEchoChar(mostrar.isSelected() ? (char) 0 : '•'));
        copiar.addActionListener(e -> copiarSenha());
        fechar.addActionListener(e -> dispose());

        limparClipboard = new Timer(SEGUNDOS_CLIPBOARD * 1000, e -> limparClipboard());
        limparClipboard.setRepeats(false);

        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "fechar");
        getRootPane().getActionMap().put("fechar", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                dispose();
            }
        });

        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowOpened(java.awt.event.WindowEvent e) {
                campoSenha.requestFocusInWindow();
                campoSenha.selectAll();
            }

            @Override
            public void windowClosed(java.awt.event.WindowEvent e) {
                campoSenha.setText("");
            }
        });

        pack();
        setLocationRelativeTo(dono);
    }

    private JPanel criarConteudo(Senha registro) {
        JPanel conteudo = new JPanel();
        conteudo.setBackground(EstiloSwing.SUPERFICIE);
        conteudo.setLayout(new BoxLayout(conteudo, BoxLayout.Y_AXIS));
        conteudo.setBorder(new EmptyBorder(26, 30, 22, 30));
        conteudo.setPreferredSize(new Dimension(
                nota == null || nota.isBlank() ? 460 : 490,
                nota == null || nota.isBlank() ? 300 : 340));

        JLabel titulo = EstiloSwing.titulo(registro.getServico(), 21,
                EstiloSwing.PRIMARIA);
        titulo.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitulo = new JLabel("Login: " + registro.getLogin());
        subtitulo.setFont(EstiloSwing.fonte(13, Font.PLAIN));
        subtitulo.setForeground(EstiloSwing.TEXTO_SUAVE);
        subtitulo.setAlignmentX(Component.LEFT_ALIGNMENT);

        campoSenha.setEditable(false);
        campoSenha.setFont(new Font(Font.MONOSPACED, Font.BOLD, 19));
        campoSenha.setForeground(EstiloSwing.TEXTO);
        campoSenha.setBackground(new Color(0xF9FAFB));
        campoSenha.setHorizontalAlignment(JPasswordField.CENTER);
        campoSenha.setBorder(new CompoundBorder(
                new LineBorder(EstiloSwing.BORDA, 1, true),
                new EmptyBorder(14, 12, 14, 12)
        ));
        campoSenha.setAlignmentX(Component.LEFT_ALIGNMENT);
        campoSenha.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));

        mostrar.setOpaque(false);
        mostrar.setFont(EstiloSwing.fonte(12, Font.PLAIN));
        mostrar.setForeground(EstiloSwing.TEXTO_SUAVE);
        mostrar.setFocusPainted(false);

        JPanel opcoes = new JPanel(new BorderLayout(8, 0));
        opcoes.setOpaque(false);
        opcoes.setAlignmentX(Component.LEFT_ALIGNMENT);
        opcoes.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        opcoes.add(mostrar, BorderLayout.WEST);
        opcoes.add(copiar, BorderLayout.EAST);

        status.setFont(EstiloSwing.fonte(11, Font.PLAIN));
        status.setForeground(EstiloSwing.TEXTO_SUAVE);
        status.setAlignmentX(Component.LEFT_ALIGNMENT);
        status.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));

        JPanel rodape = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        rodape.setOpaque(false);
        rodape.setAlignmentX(Component.LEFT_ALIGNMENT);
        rodape.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        rodape.add(fechar);

        conteudo.add(titulo);
        conteudo.add(Box.createVerticalStrut(5));
        conteudo.add(subtitulo);

        if (nota != null && !nota.isBlank()) {
            JLabel aviso = new JLabel(nota);
            aviso.setFont(EstiloSwing.fonte(12, Font.BOLD));
            aviso.setForeground(EstiloSwing.DESTAQUE);
            aviso.setAlignmentX(Component.LEFT_ALIGNMENT);
            conteudo.add(Box.createVerticalStrut(8));
            conteudo.add(aviso);
        }

        conteudo.add(Box.createVerticalStrut(20));
        conteudo.add(campoSenha);
        conteudo.add(Box.createVerticalStrut(12));
        conteudo.add(opcoes);
        conteudo.add(Box.createVerticalStrut(6));
        conteudo.add(status);
        conteudo.add(Box.createVerticalGlue());
        conteudo.add(rodape);

        return conteudo;
    }

    private void copiarSenha() {
        try {
            Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
            clipboard.setContents(new StringSelection(valorSenha), null);
            status.setForeground(EstiloSwing.DESTAQUE);
            status.setText("Copiada. A área de transferência será limpa em "
                    + SEGUNDOS_CLIPBOARD + " segundos.");
            limparClipboard.restart();
        } catch (Exception e) {
            status.setForeground(EstiloSwing.PERIGO);
            status.setText("Não foi possível copiar para a área de transferência.");
        }
    }

    private void limparClipboard() {
        try {
            Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();

            if (clipboard.isDataFlavorAvailable(DataFlavor.stringFlavor)) {
                Object atual = clipboard.getData(DataFlavor.stringFlavor);

                if (valorSenha.equals(atual)) {
                    clipboard.setContents(new StringSelection(""), null);
                    status.setForeground(EstiloSwing.TEXTO_SUAVE);
                    status.setText("Área de transferência limpa.");
                }
            }
        } catch (Exception ignorada) {
            // Se o clipboard estiver indisponível, não há o que limpar.
        }
    }
}

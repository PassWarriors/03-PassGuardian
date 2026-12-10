package br.com.passwarriors.passguardian.visao.swing;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

import javax.swing.AbstractAction;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.KeyStroke;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;

import br.com.passwarriors.passguardian.modelo.Senha;

/**
 * Mostra uma senha recém-gerada e permite copiá-la com segurança.
 */
@SuppressWarnings({"serial", "this-escape"})
public final class DialogoMostrarSenha extends JDialog {

    private static final int SEGUNDOS_CLIPBOARD = 30;

    private final String valorSenha;
    private final JPasswordField campoSenha = new JPasswordField();
    private final JLabel status = new JLabel(" ");
    private final Timer limparClipboard;

    public DialogoMostrarSenha(Window dono, Senha registro, String valorSenha) {
        this(dono, registro, valorSenha, null);
    }

    public DialogoMostrarSenha(Window dono, Senha registro, String valorSenha,
                               String nota) {
        super(dono, "Senha substituída", ModalityType.APPLICATION_MODAL);
        this.valorSenha = valorSenha;

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);
        setContentPane(criarConteudo(registro, nota));

        campoSenha.setText(valorSenha);
        campoSenha.setEchoChar((char) 0);

        limparClipboard = new Timer(SEGUNDOS_CLIPBOARD * 1000,
                e -> limparClipboard());
        limparClipboard.setRepeats(false);

        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "fechar");
        getRootPane().getActionMap().put("fechar", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                dispose();
            }
        });

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                campoSenha.requestFocusInWindow();
                campoSenha.selectAll();
            }

            @Override
            public void windowClosed(WindowEvent e) {
                campoSenha.setText("");
            }
        });

        pack();
        setLocationRelativeTo(dono);
    }

    private JPanel criarConteudo(Senha registro, String nota) {
        JPanel conteudo = new JPanel(new BorderLayout(0, 18));
        conteudo.setBackground(EstiloSwing.SUPERFICIE);
        conteudo.setBorder(new EmptyBorder(26, 30, 20, 30));

        JPanel cabecalho = new JPanel(new BorderLayout(16, 0));
        cabecalho.setOpaque(false);

        JLabel icone = new JLabel(new IconeSucesso(50));
        icone.setVerticalAlignment(JLabel.TOP);

        JPanel textos = new JPanel();
        textos.setOpaque(false);
        textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));

        JLabel titulo = EstiloSwing.titulo(
                "Senha substituída com sucesso", 20, EstiloSwing.TEXTO);
        titulo.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel contexto = EstiloSwing.texto(
                registro.getServico() + "  •  " + registro.getLogin(),
                12, EstiloSwing.TEXTO_SUAVE);
        contexto.setAlignmentX(Component.LEFT_ALIGNMENT);

        textos.add(titulo);
        textos.add(Box.createVerticalStrut(5));
        textos.add(contexto);

        cabecalho.add(icone, BorderLayout.WEST);
        cabecalho.add(textos, BorderLayout.CENTER);

        JPanel corpo = new JPanel();
        corpo.setOpaque(false);
        corpo.setLayout(new BoxLayout(corpo, BoxLayout.Y_AXIS));

        JLabel instrucao = EstiloSwing.texto(
                "Copie a nova senha e atualize o serviço correspondente.",
                13, EstiloSwing.TEXTO_SUAVE);
        instrucao.setAlignmentX(Component.LEFT_ALIGNMENT);

        campoSenha.setEditable(false);
        EstiloSwing.estilizarCampo(campoSenha);
        campoSenha.setFont(new Font(Font.MONOSPACED, Font.BOLD, 19));
        campoSenha.setForeground(EstiloSwing.DESTAQUE);
        campoSenha.setBackground(EstiloSwing.SUPERFICIE_SUAVE);
        campoSenha.setHorizontalAlignment(JPasswordField.CENTER);
        campoSenha.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        campoSenha.setPreferredSize(new Dimension(420, 56));
        campoSenha.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel opcoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        opcoes.setOpaque(false);
        opcoes.setAlignmentX(Component.LEFT_ALIGNMENT);
        opcoes.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));

        JButton copiar = EstiloSwing.primario("Copiar senha",
                Icones.copiar(16, Color.WHITE));
        JButton fechar = EstiloSwing.secundario("Fechar");

        copiar.addActionListener(e -> copiarSenha());
        fechar.addActionListener(e -> dispose());

        opcoes.add(fechar);
        opcoes.add(copiar);

        status.setFont(EstiloSwing.fonte(11, Font.PLAIN));
        status.setForeground(EstiloSwing.TEXTO_SUAVE);
        status.setAlignmentX(Component.LEFT_ALIGNMENT);

        corpo.add(instrucao);
        corpo.add(Box.createVerticalStrut(14));
        corpo.add(campoSenha);
        corpo.add(Box.createVerticalStrut(6));
        corpo.add(status);

        if (nota != null && !nota.trim().isEmpty()) {
            JLabel aviso = EstiloSwing.texto(nota, 12, EstiloSwing.AVISO);
            aviso.setAlignmentX(Component.LEFT_ALIGNMENT);
            corpo.add(Box.createVerticalStrut(10));
            corpo.add(aviso);
        }

        corpo.add(Box.createVerticalGlue());
        corpo.add(opcoes);

        conteudo.add(cabecalho, BorderLayout.NORTH);
        conteudo.add(corpo, BorderLayout.CENTER);
        getRootPane().setDefaultButton(copiar);

        return conteudo;
    }

    private void copiarSenha() {
        try {
            Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
            clipboard.setContents(new StringSelection(valorSenha), null);
            status.setForeground(EstiloSwing.SUCESSO);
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

    private static final class IconeSucesso implements Icon {

        private final int tamanho;

        private IconeSucesso(int tamanho) {
            this.tamanho = tamanho;
        }

        @Override
        public int getIconWidth() {
            return tamanho;
        }

        @Override
        public int getIconHeight() {
            return tamanho;
        }

        @Override
        public void paintIcon(Component componente, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.translate(x, y);
            g2.setColor(EstiloSwing.SUCESSO);
            g2.fillOval(0, 0, tamanho, tamanho);
            Icon desenho = Icones.check(28, Color.WHITE);
            int margem = (tamanho - desenho.getIconWidth()) / 2;
            desenho.paintIcon(componente, g2, margem, margem + 1);
            g2.dispose();
        }
    }
}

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
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;

import javax.swing.AbstractAction;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;

/**
 * Diálogo unificado para avisos, erros e confirmações.
 */
@SuppressWarnings({"serial", "this-escape"})
public final class DialogoMensagem extends JDialog {

    public enum Tipo {
        INFO(EstiloSwing.DESTAQUE, Icones.info(24, Color.WHITE)),
        SUCESSO(EstiloSwing.SUCESSO, Icones.check(24, Color.WHITE)),
        AVISO(EstiloSwing.AVISO, Icones.aviso(24, Color.WHITE)),
        ERRO(EstiloSwing.PERIGO, Icones.aviso(24, Color.WHITE)),
        PERGUNTA(EstiloSwing.DESTAQUE, Icones.info(24, Color.WHITE));

        private final Color cor;
        private final Icon icone;

        Tipo(Color cor, Icon icone) {
            this.cor = cor;
            this.icone = icone;
        }
    }

    private boolean confirmado;

    private DialogoMensagem(Window dono, String titulo, String mensagem,
                            Tipo tipo, String rotuloConfirmar,
                            boolean perigo, boolean confirmacao) {
        super(dono, "PassGuardian", ModalityType.APPLICATION_MODAL);

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);
        setContentPane(criarConteudo(titulo, mensagem, tipo,
                rotuloConfirmar, perigo, confirmacao));

        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "fechar");
        getRootPane().getActionMap().put("fechar", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                dispose();
            }
        });

        pack();
        setLocationRelativeTo(dono);
    }

    public static void info(Component pai, String titulo, String mensagem) {
        new DialogoMensagem(EstiloSwing.janelaDe(pai), titulo, mensagem,
                Tipo.INFO, null, false, false).setVisible(true);
    }

    public static void sucesso(Component pai, String titulo, String mensagem) {
        new DialogoMensagem(EstiloSwing.janelaDe(pai), titulo, mensagem,
                Tipo.SUCESSO, null, false, false).setVisible(true);
    }

    public static void aviso(Component pai, String titulo, String mensagem) {
        new DialogoMensagem(EstiloSwing.janelaDe(pai), titulo, mensagem,
                Tipo.AVISO, null, false, false).setVisible(true);
    }

    public static void erro(Component pai, String titulo, String mensagem) {
        new DialogoMensagem(EstiloSwing.janelaDe(pai), titulo, mensagem,
                Tipo.ERRO, null, false, false).setVisible(true);
    }

    public static boolean confirmar(Component pai, String titulo, String mensagem,
                                    String rotuloConfirmar, boolean perigo) {
        DialogoMensagem dialogo = new DialogoMensagem(
                EstiloSwing.janelaDe(pai), titulo, mensagem,
                perigo ? Tipo.AVISO : Tipo.PERGUNTA,
                rotuloConfirmar, perigo, true);
        dialogo.setVisible(true);
        return dialogo.confirmado;
    }

    private JPanel criarConteudo(String titulo, String mensagem, Tipo tipo,
                                 String rotuloConfirmar, boolean perigo,
                                 boolean confirmacao) {
        JPanel conteudo = new JPanel(new BorderLayout(0, 18));
        conteudo.setBackground(EstiloSwing.SUPERFICIE);
        conteudo.setBorder(new javax.swing.border.EmptyBorder(26, 28, 20, 28));

        JPanel cabecalho = new JPanel(new BorderLayout(16, 0));
        cabecalho.setOpaque(false);

        JLabel icone = new JLabel(new IconeStatus(tipo.cor, tipo.icone, 46));
        icone.setVerticalAlignment(JLabel.TOP);

        JPanel textos = new JPanel();
        textos.setOpaque(false);
        textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));

        JLabel rotuloTitulo = EstiloSwing.titulo(titulo, 18, EstiloSwing.TEXTO);
        rotuloTitulo.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextArea area = new JTextArea(mensagem);
        area.setEditable(false);
        area.setFocusable(false);
        area.setOpaque(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(EstiloSwing.fonte(13, Font.PLAIN));
        area.setForeground(EstiloSwing.TEXTO_SUAVE);
        area.setBorder(null);
        area.setColumns(38);
        area.setRows(Math.min(6, Math.max(2, mensagem.length() / 62 + 1)));
        area.setAlignmentX(Component.LEFT_ALIGNMENT);

        textos.add(rotuloTitulo);
        textos.add(Box.createVerticalStrut(7));
        textos.add(area);

        cabecalho.add(icone, BorderLayout.WEST);
        cabecalho.add(textos, BorderLayout.CENTER);

        conteudo.add(cabecalho, BorderLayout.CENTER);
        conteudo.add(criarRodape(rotuloConfirmar, perigo, confirmacao),
                BorderLayout.SOUTH);

        return conteudo;
    }

    private JPanel criarRodape(String rotuloConfirmar, boolean perigo,
                               boolean confirmacao) {
        JPanel rodape = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rodape.setOpaque(false);

        if (confirmacao) {
            JButton cancelar = EstiloSwing.secundario("Cancelar");
            JButton confirmar = perigo
                    ? EstiloSwing.perigo(rotuloConfirmar)
                    : EstiloSwing.primario(rotuloConfirmar);

            cancelar.addActionListener(e -> dispose());
            confirmar.addActionListener(e -> {
                confirmado = true;
                dispose();
            });

            rodape.add(cancelar);
            rodape.add(confirmar);
            getRootPane().setDefaultButton(perigo ? cancelar : confirmar);
        } else {
            JButton fechar = EstiloSwing.primario("Entendi");
            fechar.addActionListener(e -> dispose());
            rodape.add(fechar);
            getRootPane().setDefaultButton(fechar);
        }

        return rodape;
    }

    private static final class IconeStatus implements Icon {

        private final Color cor;
        private final Icon icone;
        private final int tamanho;

        private IconeStatus(Color cor, Icon icone, int tamanho) {
            this.cor = cor;
            this.icone = icone;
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
            g2.setColor(cor);
            g2.fillOval(0, 0, tamanho, tamanho);
            int margem = (tamanho - icone.getIconWidth()) / 2;
            icone.paintIcon(componente, g2, margem, margem + 1);
            g2.dispose();
        }
    }
}

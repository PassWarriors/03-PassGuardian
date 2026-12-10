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
import java.util.Locale;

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
import javax.swing.border.EmptyBorder;

/**
 * Resultado da verificação de vazamentos no Pwned Passwords.
 */
@SuppressWarnings({"serial", "this-escape"})
public final class DialogoVazamento extends JDialog {

    private static final int TAMANHO_ICONE = 54;

    private boolean substituir;

    private DialogoVazamento(Window dono, String servico, long vazamentos) {
        super(dono, "Verificação de vazamento", ModalityType.APPLICATION_MODAL);

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);
        setContentPane(criarConteudo(servico, vazamentos));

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

    /**
     * Mostra o aviso de senha vazada e pergunta se ela deve ser substituída.
     */
    public static boolean perguntarSubstituicao(Window dono, String servico,
                                                long vazamentos) {
        DialogoVazamento dialogo = new DialogoVazamento(dono, servico, vazamentos);
        dialogo.setVisible(true);
        return dialogo.substituir;
    }

    /**
     * Mostra a confirmação de que nenhum vazamento foi encontrado.
     */
    public static void mostrarSemVazamentos(Window dono, String servico) {
        new DialogoVazamento(dono, servico, 0).setVisible(true);
    }

    private JPanel criarConteudo(String servico, long vazamentos) {
        boolean vazada = vazamentos > 0;

        JPanel conteudo = new JPanel(new BorderLayout(0, 20));
        conteudo.setBackground(EstiloSwing.SUPERFICIE);
        conteudo.setBorder(new EmptyBorder(26, 28, 20, 28));
        conteudo.setPreferredSize(new Dimension(540, vazada ? 310 : 285));

        JPanel cabecalho = new JPanel(new BorderLayout(18, 0));
        cabecalho.setOpaque(false);

        JLabel icone = new JLabel(new IconeStatus(vazada, TAMANHO_ICONE));
        icone.setVerticalAlignment(JLabel.TOP);

        JPanel textos = new JPanel();
        textos.setOpaque(false);
        textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));

        JLabel titulo = EstiloSwing.titulo(
                vazada ? "Senha encontrada em vazamentos" : "Nenhum vazamento encontrado",
                19, vazada ? EstiloSwing.PERIGO : EstiloSwing.SUCESSO);
        titulo.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel contexto = EstiloSwing.texto(
                servico == null || servico.trim().isEmpty()
                        ? "Senha selecionada"
                        : "Serviço: " + servico,
                12, EstiloSwing.TEXTO_SUAVE);
        contexto.setAlignmentX(Component.LEFT_ALIGNMENT);

        textos.add(titulo);
        textos.add(Box.createVerticalStrut(5));
        textos.add(contexto);

        cabecalho.add(icone, BorderLayout.WEST);
        cabecalho.add(textos, BorderLayout.CENTER);

        JTextArea mensagem = new JTextArea(textoResultado(vazada, vazamentos));
        mensagem.setEditable(false);
        mensagem.setFocusable(false);
        mensagem.setOpaque(false);
        mensagem.setLineWrap(true);
        mensagem.setWrapStyleWord(true);
        mensagem.setFont(EstiloSwing.fonte(13, Font.PLAIN));
        mensagem.setForeground(EstiloSwing.TEXTO);
        mensagem.setBorder(null);
        mensagem.setRows(vazada ? 4 : 3);
        mensagem.setColumns(40);

        JLabel privacidade = new JLabel(
                "Sua senha não foi enviada. A consulta usa k-anonymity.");
        privacidade.setFont(EstiloSwing.fonte(11, Font.PLAIN));
        privacidade.setForeground(EstiloSwing.TEXTO_FRACO);
        privacidade.setIcon(Icones.cadeado(14, EstiloSwing.TEXTO_FRACO));
        privacidade.setIconTextGap(6);

        JPanel corpo = new JPanel();
        corpo.setOpaque(false);
        corpo.setLayout(new BoxLayout(corpo, BoxLayout.Y_AXIS));
        mensagem.setAlignmentX(Component.LEFT_ALIGNMENT);
        privacidade.setAlignmentX(Component.LEFT_ALIGNMENT);
        corpo.add(mensagem);
        corpo.add(Box.createVerticalStrut(10));
        corpo.add(privacidade);

        conteudo.add(cabecalho, BorderLayout.NORTH);
        conteudo.add(corpo, BorderLayout.CENTER);
        conteudo.add(criarRodape(vazada), BorderLayout.SOUTH);

        return conteudo;
    }

    private JPanel criarRodape(boolean vazada) {
        JPanel rodape = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rodape.setOpaque(false);

        if (vazada) {
            JButton manter = EstiloSwing.secundario("Manter por enquanto");
            JButton substituirSenha = EstiloSwing.primario("Substituir senha");

            manter.addActionListener(e -> dispose());
            substituirSenha.addActionListener(e -> {
                this.substituir = true;
                dispose();
            });

            rodape.add(manter);
            rodape.add(substituirSenha);
            getRootPane().setDefaultButton(substituirSenha);
        } else {
            JButton fechar = EstiloSwing.primario("Fechar");
            fechar.addActionListener(e -> dispose());
            rodape.add(fechar);
            getRootPane().setDefaultButton(fechar);
        }

        return rodape;
    }

    private static String textoResultado(boolean vazada, long vazamentos) {
        if (!vazada) {
            return "Esta senha não aparece em nenhuma base pública conhecida "
                    + "do Pwned Passwords. Continue usando uma senha diferente "
                    + "para cada serviço.";
        }

        String quantidade = String.format(
                Locale.forLanguageTag("pt-BR"), "%,d", vazamentos);

        return "Esta senha já apareceu " + quantidade + " vezes em bases de "
                + "dados públicas. Outras pessoas podem estar usando os mesmos "
                + "dados. Recomendamos substituí-la agora por uma senha "
                + "aleatória e forte.";
    }

    private static final class IconeStatus implements Icon {

        private final boolean vazada;
        private final int tamanho;

        private IconeStatus(boolean vazada, int tamanho) {
            this.vazada = vazada;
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

            Color cor = vazada ? EstiloSwing.PERIGO : EstiloSwing.SUCESSO;
            g2.setColor(cor);
            g2.fillOval(0, 0, tamanho, tamanho);

            Icon desenho = vazada
                    ? Icones.aviso(28, Color.WHITE)
                    : Icones.check(28, Color.WHITE);
            int margem = (tamanho - desenho.getIconWidth()) / 2;
            desenho.paintIcon(componente, g2, margem, margem + 1);

            g2.dispose();
        }
    }
}

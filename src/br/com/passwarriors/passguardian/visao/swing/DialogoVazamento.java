package br.com.passwarriors.passguardian.visao.swing;

import java.awt.BasicStroke;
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
import java.awt.geom.Path2D;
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
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;

/**
 * Diálogo que informa o resultado da consulta ao Pwned Passwords.
 *
 * <p>Quando há vazamentos, oferece a substituição por uma senha aleatória.
 * Quando não há, exibe um ícone de confirmação e a mensagem de que nenhum
 * vazamento foi encontrado.</p>
 */
@SuppressWarnings({"serial", "this-escape"})
public final class DialogoVazamento extends JDialog {

    private static final int TAMANHO_ICONE = 92;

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
     *
     * @return {@code true} quando o usuário escolhe substituir a senha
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

        JPanel conteudo = new JPanel(new BorderLayout(0, 18));
        conteudo.setBackground(EstiloSwing.SUPERFICIE);
        conteudo.setBorder(new EmptyBorder(28, 30, 22, 30));
        conteudo.setPreferredSize(new Dimension(580, vazada ? 275 : 235));

        JLabel icone = new JLabel(new IconeStatus(vazada, TAMANHO_ICONE));
        icone.setVerticalAlignment(SwingConstants.TOP);

        JPanel textos = new JPanel();
        textos.setOpaque(false);
        textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));

        JLabel contexto = new JLabel(servico == null || servico.isBlank()
                ? "Senha selecionada"
                : "Senha do serviço " + servico);
        contexto.setFont(EstiloSwing.fonte(12, Font.BOLD));
        contexto.setForeground(EstiloSwing.TEXTO_SUAVE);
        contexto.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextArea mensagem = new JTextArea(textoResultado(vazada, vazamentos));
        mensagem.setEditable(false);
        mensagem.setFocusable(false);
        mensagem.setOpaque(false);
        mensagem.setLineWrap(true);
        mensagem.setWrapStyleWord(true);
        mensagem.setFont(EstiloSwing.fonte(15, Font.PLAIN));
        mensagem.setForeground(EstiloSwing.TEXTO);
        mensagem.setBorder(null);
        mensagem.setRows(vazada ? 4 : 2);
        mensagem.setColumns(38);
        mensagem.setMaximumSize(new Dimension(
                Integer.MAX_VALUE, mensagem.getPreferredSize().height));
        mensagem.setAlignmentX(Component.LEFT_ALIGNMENT);

        textos.add(contexto);
        textos.add(Box.createVerticalStrut(9));
        textos.add(mensagem);

        if (vazada) {
            JLabel dica = new JLabel(
                    "A nova senha terá a mesma quantidade de caracteres.");
            dica.setFont(EstiloSwing.fonte(12, Font.PLAIN));
            dica.setForeground(EstiloSwing.TEXTO_SUAVE);
            dica.setAlignmentX(Component.LEFT_ALIGNMENT);

            textos.add(Box.createVerticalStrut(10));
            textos.add(dica);
        }

        JPanel centro = new JPanel(new BorderLayout(22, 0));
        centro.setOpaque(false);
        centro.add(icone, BorderLayout.WEST);
        centro.add(textos, BorderLayout.CENTER);

        conteudo.add(centro, BorderLayout.CENTER);
        conteudo.add(criarRodape(vazada), BorderLayout.SOUTH);
        return conteudo;
    }

    private JPanel criarRodape(boolean vazada) {
        JPanel rodape = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rodape.setOpaque(false);

        if (vazada) {
            JButton manter = EstiloSwing.secundario("Manter senha");
            JButton substituirSenha = EstiloSwing.primario("Substituir senha");

            manter.addActionListener(e -> dispose());
            substituirSenha.addActionListener(e -> {
                this.substituir = true;
                dispose();
            });

            rodape.add(manter);
            rodape.add(substituirSenha);
            getRootPane().setDefaultButton(manter);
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
            return "Não detectamos vazamentos atrelados a esta senha.";
        }

        String quantidade = String.format(
                Locale.forLanguageTag("pt-BR"), "%,d", vazamentos);

        return "AVISO! Detectamos que sua senha já foi vazada "
                + quantidade
                + " vezes em bancos de dados públicos na web. Deseja substituir?";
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

            g2.setColor(vazada ? EstiloSwing.PERIGO : EstiloSwing.DESTAQUE);
            g2.fillOval(0, 0, tamanho, tamanho);

            g2.setColor(Color.WHITE);

            if (vazada) {
                int largura = Math.max(7, tamanho / 9);
                int altura = (int) (tamanho * 0.34);
                int topo = (int) (tamanho * 0.20);
                g2.fillRoundRect(
                        (tamanho - largura) / 2,
                        topo,
                        largura,
                        altura,
                        largura,
                        largura
                );

                int ponto = Math.max(7, tamanho / 10);
                g2.fillOval(
                        (tamanho - ponto) / 2,
                        (int) (tamanho * 0.64),
                        ponto,
                        ponto
                );
            } else {
                Path2D confere = new Path2D.Double();
                confere.moveTo(tamanho * 0.25, tamanho * 0.52);
                confere.lineTo(tamanho * 0.43, tamanho * 0.70);
                confere.lineTo(tamanho * 0.76, tamanho * 0.33);

                g2.setStroke(new BasicStroke(
                        tamanho / 8.0f,
                        BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND
                ));
                g2.draw(confere);
            }

            g2.dispose();
        }
    }
}

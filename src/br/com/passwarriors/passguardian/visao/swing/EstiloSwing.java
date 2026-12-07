package br.com.passwarriors.passguardian.visao.swing;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;

import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPasswordField;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.text.JTextComponent;

/**
 * Identidade visual e componentes compartilhados da interface Swing.
 */
@SuppressWarnings("serial")
public final class EstiloSwing {

    public static final String VERSAO = "1.2.1";

    public static final Color FUNDO = new Color(0xF4F6FA);
    public static final Color SUPERFICIE = Color.WHITE;
    public static final Color PRIMARIA = new Color(0x17324D);
    public static final Color PRIMARIA_HOVER = new Color(0x224666);
    public static final Color DESTAQUE = new Color(0x0F766E);
    public static final Color DESTAQUE_HOVER = new Color(0x115E59);
    public static final Color PERIGO = new Color(0xB91C1C);
    public static final Color PERIGO_HOVER = new Color(0xFEE2E2);
    public static final Color TEXTO = new Color(0x111827);
    public static final Color TEXTO_SUAVE = new Color(0x6B7280);
    public static final Color BORDA = new Color(0xE5E7EB);
    public static final Color SELECAO = new Color(0xE0F2F1);
    public static final Color LINHA_ALTERNADA = new Color(0xFBFCFD);

    private static final String FAMILIA = "SansSerif";

    private EstiloSwing() {
    }

    public static void aplicar() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception ignorada) {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception tambemIgnorada) {
                // Mantém o look and feel padrão.
            }
        }

        UIManager.put("control", FUNDO);
        UIManager.put("info", SUPERFICIE);
        UIManager.put("nimbusBase", PRIMARIA);
        UIManager.put("nimbusBlueGrey", BORDA);
        UIManager.put("nimbusFocus", DESTAQUE);
        UIManager.put("nimbusLightBackground", SUPERFICIE);
        UIManager.put("nimbusSelectionBackground", DESTAQUE);
        UIManager.put("text", TEXTO);
        UIManager.put("Table.showGrid", false);
        UIManager.put("Table.intercellSpacing", new Dimension(0, 1));
        UIManager.put("TableHeader.font", fonte(12, Font.BOLD));
        UIManager.put("OptionPane.background", SUPERFICIE);
        UIManager.put("OptionPane.messageForeground", TEXTO);
        UIManager.put("OptionPane.messageFont", fonte(14, Font.PLAIN));
        UIManager.put("OptionPane.buttonFont", fonte(13, Font.BOLD));
    }

    public static Font fonte(int tamanho, int estilo) {
        return new Font(FAMILIA, estilo, tamanho);
    }

    public static JLabel titulo(String texto, int tamanho, Color cor) {
        JLabel rotulo = new JLabel(texto);
        rotulo.setFont(fonte(tamanho, Font.BOLD));
        rotulo.setForeground(cor);
        return rotulo;
    }

    public static JTextField campo(int colunas) {
        JTextField campo = new JTextField(colunas);
        estilizarCampo(campo);
        return campo;
    }

    public static JPasswordField campoSenha(int colunas) {
        JPasswordField campo = new JPasswordField(colunas);
        estilizarCampo(campo);
        return campo;
    }

    public static void estilizarCampo(JTextComponent campo) {
        campo.setFont(fonte(14, Font.PLAIN));
        campo.setForeground(TEXTO);
        campo.setCaretColor(TEXTO);
        campo.setBackground(SUPERFICIE);
        campo.setBorder(bordaCampo(BORDA, 12));

        campo.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                campo.setBorder(bordaCampo(DESTAQUE, 12));
            }

            @Override
            public void focusLost(FocusEvent e) {
                campo.setBorder(bordaCampo(BORDA, 12));
            }
        });
    }

    private static Border bordaCampo(Color cor, int margemEsquerda) {
        return new CompoundBorder(
                new LineBorder(cor, 1, true),
                new EmptyBorder(9, margemEsquerda, 9, 12)
        );
    }

    public static JButton primario(String texto) {
        return new Botao(texto, DESTAQUE, DESTAQUE_HOVER, Color.WHITE, true);
    }

    public static JButton escuro(String texto) {
        return new Botao(texto, PRIMARIA, PRIMARIA_HOVER, Color.WHITE, true);
    }

    public static JButton secundario(String texto) {
        return new Botao(texto, SUPERFICIE, new Color(0xF3F4F6), TEXTO, false);
    }

    public static JButton perigo(String texto) {
        return new Botao(texto, new Color(0xFEF2F2), PERIGO_HOVER, PERIGO, false);
    }

    public static JButton link(String texto) {
        JButton botao = new JButton(texto);
        botao.setFont(fonte(13, Font.BOLD));
        botao.setForeground(DESTAQUE);
        botao.setContentAreaFilled(false);
        botao.setBorder(new EmptyBorder(4, 4, 4, 4));
        botao.setFocusPainted(false);
        botao.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return botao;
    }

    public static CampoBusca campoBusca(String dica) {
        return new CampoBusca(dica);
    }

    public static void configurarTabela(JTable tabela) {
        tabela.setFont(fonte(13, Font.PLAIN));
        tabela.setForeground(TEXTO);
        tabela.setBackground(SUPERFICIE);
        tabela.setRowHeight(38);
        tabela.setShowVerticalLines(false);
        tabela.setShowHorizontalLines(true);
        tabela.setGridColor(new Color(0xF3F4F6));
        tabela.setIntercellSpacing(new Dimension(0, 1));
        tabela.setFillsViewportHeight(true);
        tabela.setSelectionBackground(SELECAO);
        tabela.setSelectionForeground(TEXTO);
        tabela.setRowSelectionAllowed(true);
        tabela.setColumnSelectionAllowed(false);

        tabela.getTableHeader().setReorderingAllowed(false);
        tabela.getTableHeader().setPreferredSize(new Dimension(0, 40));
        tabela.getTableHeader().setFont(fonte(12, Font.BOLD));
        tabela.getTableHeader().setForeground(TEXTO_SUAVE);
        tabela.getTableHeader().setBackground(new Color(0xF9FAFB));
        tabela.getTableHeader().setBorder(new MatteBorder(0, 0, 1, 0, BORDA));
        tabela.getTableHeader().setDefaultRenderer(new RendererCabecalho());
    }

    public static DefaultTableCellRenderer rendererCelula(int alinhamento, Color corTexto) {
        return new RendererCelula(alinhamento, corTexto);
    }

    public static Icon iconeEscudo(int tamanho, Color cor) {
        return new Icon() {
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
                g2.translate(x, y);
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                double escala = tamanho / 64.0;
                g2.scale(escala, escala);

                Path2D escudo = new Path2D.Double();
                escudo.moveTo(32, 5);
                escudo.lineTo(55, 15);
                escudo.lineTo(52, 39);
                escudo.curveTo(49, 50, 41, 57, 32, 61);
                escudo.curveTo(23, 57, 15, 50, 12, 39);
                escudo.lineTo(9, 15);
                escudo.closePath();

                g2.setColor(cor);
                g2.fill(escudo);

                g2.setColor(cor.equals(Color.WHITE) ? PRIMARIA : SUPERFICIE);
                g2.fillRoundRect(24, 31, 16, 13, 3, 3);
                g2.setStroke(new BasicStroke(3.0f, BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND));
                g2.drawArc(25, 21, 14, 18, 0, 180);
                g2.dispose();
            }
        };
    }

    public static Image criarImagemIcone() {
        BufferedImage imagem = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = imagem.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(PRIMARIA);
        g2.fillRoundRect(0, 0, 64, 64, 16, 16);
        iconeEscudo(48, Color.WHITE).paintIcon(null, g2, 8, 8);
        g2.dispose();
        return imagem;
    }

    public static void erro(Component pai, String mensagem) {
        JOptionPane.showMessageDialog(pai, mensagem, "PassGuardian",
                JOptionPane.ERROR_MESSAGE);
    }

    public static void info(Component pai, String mensagem) {
        JOptionPane.showMessageDialog(pai, mensagem, "PassGuardian",
                JOptionPane.INFORMATION_MESSAGE);
    }

    public static boolean confirmar(Component pai, String mensagem, String titulo) {
        return JOptionPane.showConfirmDialog(pai, mensagem, titulo,
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE)
                == JOptionPane.YES_OPTION;
    }

    /**
     * Botão arredondado com cores próprias, independente do look and feel.
     */
    public static final class Botao extends JButton {

        private final Color fundo;
        private final Color hover;
        private final Color corTexto;
        private final boolean preenchido;

        private Botao(String rotulo, Color fundo, Color hover, Color corTexto,
                      boolean preenchido) {
            super(rotulo);
            this.fundo = fundo;
            this.hover = hover;
            this.corTexto = corTexto;
            this.preenchido = preenchido;

            setFont(fonte(13, Font.BOLD));
            setForeground(corTexto);
            setBorder(new EmptyBorder(10, 18, 10, 18));
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            Color cor;
            if (!isEnabled()) {
                cor = new Color(0xE5E7EB);
            } else if (getModel().isPressed()) {
                cor = escurecer(hover);
            } else if (getModel().isRollover()) {
                cor = hover;
            } else {
                cor = fundo;
            }

            g2.setColor(cor);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);

            if (!preenchido) {
                g2.setColor(isEnabled() ? BORDA : new Color(0xD1D5DB));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            }

            g2.dispose();
            setForeground(isEnabled() ? corTexto : TEXTO_SUAVE);
            super.paintComponent(g);
        }

        private static Color escurecer(Color cor) {
            return new Color(
                    Math.max(0, cor.getRed() - 14),
                    Math.max(0, cor.getGreen() - 14),
                    Math.max(0, cor.getBlue() - 14)
            );
        }
    }

    /**
     * Campo de busca com ícone de lupa e texto de dica.
     */
    public static final class CampoBusca extends JTextField {

        private final String dica;

        private CampoBusca(String dica) {
            super(22);
            this.dica = dica;

            setFont(fonte(14, Font.PLAIN));
            setForeground(TEXTO);
            setCaretColor(TEXTO);
            setBackground(SUPERFICIE);
            setBorder(new CompoundBorder(
                    new LineBorder(BORDA, 1, true),
                    new EmptyBorder(9, 36, 9, 12)
            ));

            addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    setBorder(new CompoundBorder(
                            new LineBorder(DESTAQUE, 1, true),
                            new EmptyBorder(9, 36, 9, 12)
                    ));
                    repaint();
                }

                @Override
                public void focusLost(FocusEvent e) {
                    setBorder(new CompoundBorder(
                            new LineBorder(BORDA, 1, true),
                            new EmptyBorder(9, 36, 9, 12)
                    ));
                    repaint();
                }
            });

            getDocument().addDocumentListener(new DocumentListener() {
                @Override
                public void insertUpdate(DocumentEvent e) {
                    repaint();
                }

                @Override
                public void removeUpdate(DocumentEvent e) {
                    repaint();
                }

                @Override
                public void changedUpdate(DocumentEvent e) {
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);

            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            int centro = getHeight() / 2;
            g2.setColor(TEXTO_SUAVE);
            g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND));
            g2.drawOval(12, centro - 7, 11, 11);
            g2.drawLine(21, centro + 2, 26, centro + 7);

            if (getText().isEmpty() && !hasFocus()) {
                g2.setFont(fonte(13, Font.PLAIN));
                FontMetrics medidas = g2.getFontMetrics();
                int linha = centro + (medidas.getAscent() - medidas.getDescent()) / 2;
                g2.drawString(dica, 36, linha);
            }

            g2.dispose();
        }
    }

    private static final class RendererCabecalho extends DefaultTableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(JTable tabela, Object valor,
                                                       boolean selecionada,
                                                       boolean temFoco,
                                                       int linha, int coluna) {
            JLabel rotulo = (JLabel) super.getTableCellRendererComponent(
                    tabela, valor, selecionada, temFoco, linha, coluna);
            rotulo.setOpaque(true);
            rotulo.setBackground(new Color(0xF9FAFB));
            rotulo.setForeground(TEXTO_SUAVE);
            rotulo.setFont(fonte(12, Font.BOLD));
            rotulo.setBorder(new EmptyBorder(0, 12, 0, 12));
            rotulo.setHorizontalAlignment(LEFT);
            return rotulo;
        }
    }

    private static final class RendererCelula extends DefaultTableCellRenderer {

        private final int alinhamento;
        private final Color corTexto;

        private RendererCelula(int alinhamento, Color corTexto) {
            this.alinhamento = alinhamento;
            this.corTexto = corTexto;
        }

        @Override
        public Component getTableCellRendererComponent(JTable tabela, Object valor,
                                                       boolean selecionada,
                                                       boolean temFoco,
                                                       int linha, int coluna) {
            JLabel rotulo = (JLabel) super.getTableCellRendererComponent(
                    tabela, valor, selecionada, temFoco, linha, coluna);
            rotulo.setBorder(new EmptyBorder(0, 12, 0, 12));
            rotulo.setHorizontalAlignment(alinhamento);
            rotulo.setForeground(selecionada ? TEXTO : corTexto);

            if (!selecionada) {
                rotulo.setBackground(linha % 2 == 0 ? SUPERFICIE : LINHA_ALTERNADA);
            }

            return rotulo;
        }
    }
}

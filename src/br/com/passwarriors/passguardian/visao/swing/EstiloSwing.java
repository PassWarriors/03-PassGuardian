package br.com.passwarriors.passguardian.visao.swing;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.image.BufferedImage;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JPopupMenu;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.plaf.basic.BasicPopupMenuUI;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.text.JTextComponent;

/**
 * Identidade visual e componentes reutilizáveis da interface Swing.
 *
 * <p>A aparência é construída sobre o Nimbus, que acompanha o JDK, com
 * cores, espaçamentos e componentes desenhados pela própria aplicação.
 * Nenhuma biblioteca externa de temas é necessária.</p>
 */
@SuppressWarnings("serial")
public final class EstiloSwing {

    public static final String VERSAO = "1.7.0";

    public static final Color FUNDO = new Color(0xF4F6FB);
    public static final Color SUPERFICIE = Color.WHITE;
    public static final Color SUPERFICIE_SUAVE = new Color(0xF8FAFC);
    public static final Color CAMPO = new Color(0xF8FAFC);
    public static final Color PRIMARIA = new Color(0x1E293B);
    public static final Color PRIMARIA_HOVER = new Color(0x334155);
    public static final Color DESTAQUE = new Color(0x4F46E5);
    public static final Color DESTAQUE_ESCURO = new Color(0x4338CA);
    public static final Color DESTAQUE_HOVER = DESTAQUE_ESCURO;
    public static final Color DESTAQUE_SUAVE = new Color(0xEEF2FF);
    public static final Color DESTAQUE_BORDA = new Color(0xC7D2FE);
    public static final Color SUCESSO = new Color(0x059669);
    public static final Color SUCESSO_SUAVE = new Color(0xD1FAE5);
    public static final Color AVISO = new Color(0xB45309);
    public static final Color AVISO_SUAVE = new Color(0xFEF3C7);
    public static final Color PERIGO = new Color(0xDC2626);
    public static final Color PERIGO_HOVER = new Color(0xFEE2E2);
    public static final Color PERIGO_SUAVE = new Color(0xFEF2F2);
    public static final Color TEXTO = new Color(0x0F172A);
    public static final Color TEXTO_SUAVE = new Color(0x64748B);
    public static final Color TEXTO_FRACO = new Color(0x94A3B8);
    public static final Color BORDA = new Color(0xE2E8F0);
    public static final Color BORDA_FORTE = new Color(0xCBD5E1);
    public static final Color SELECAO = new Color(0xEEF2FF);
    public static final Color HOVER = new Color(0xF8FAFC);
    public static final Color LINHA_ALTERNADA = new Color(0xFBFCFD);

    private static final String FAMILIA = "SansSerif";

    private EstiloSwing() {
    }

    /**
     * Aplica o look and feel e os padrões globais da aplicação.
     */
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

        UIManager.put("TextField.background", SUPERFICIE);
        UIManager.put("TextField.foreground", TEXTO);
        UIManager.put("TextField.caretForeground", DESTAQUE);
        UIManager.put("PasswordField.background", SUPERFICIE);
        UIManager.put("PasswordField.foreground", TEXTO);
        UIManager.put("PasswordField.caretForeground", DESTAQUE);
        UIManager.put("TextArea.background", SUPERFICIE);
        UIManager.put("TextArea.foreground", TEXTO);

        UIManager.put("ScrollPane.background", FUNDO);
        UIManager.put("Viewport.background", SUPERFICIE);
        UIManager.put("ScrollBar.width", 10);
        UIManager.put("ScrollBar.thumb", BORDA_FORTE);
        UIManager.put("ScrollBar.track", FUNDO);

        UIManager.put("ToolTip.background", PRIMARIA);
        UIManager.put("ToolTip.foreground", Color.WHITE);
        UIManager.put("ToolTip.font", fonte(12, Font.PLAIN));
        UIManager.put("ToolTip.border", new EmptyBorder(7, 11, 7, 11));

        UIManager.put("OptionPane.background", SUPERFICIE);
        UIManager.put("OptionPane.messageForeground", TEXTO);
        UIManager.put("OptionPane.messageFont", fonte(14, Font.PLAIN));
        UIManager.put("OptionPane.buttonFont", fonte(13, Font.BOLD));

        UIManager.put("Button.defaultButtonFollowsFocus", Boolean.FALSE);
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

    public static JLabel texto(String texto, int tamanho, Color cor) {
        JLabel rotulo = new JLabel(texto);
        rotulo.setFont(fonte(tamanho, Font.PLAIN));
        rotulo.setForeground(cor);
        return rotulo;
    }

    public static JLabel rotuloSecao(String texto) {
        JLabel rotulo = new JLabel(texto.toUpperCase());
        rotulo.setFont(fonte(11, Font.BOLD));
        rotulo.setForeground(TEXTO_FRACO);
        rotulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        return rotulo;
    }

    public static JLabel rotuloCampo(String texto) {
        JLabel rotulo = new JLabel(texto);
        rotulo.setFont(fonte(12, Font.BOLD));
        rotulo.setForeground(TEXTO_SUAVE);
        rotulo.setAlignmentX(Component.LEFT_ALIGNMENT);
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
        campo.setCaretColor(DESTAQUE);
        campo.setBackground(SUPERFICIE);
        campo.setSelectionColor(DESTAQUE_BORDA);
        campo.setSelectedTextColor(TEXTO);
        campo.setBorder(bordaCampo(BORDA, 12));
        campo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        campo.setPreferredSize(new Dimension(200, 42));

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

    public static void estilizarArea(JTextArea area) {
        area.setFont(fonte(14, Font.PLAIN));
        area.setForeground(TEXTO);
        area.setCaretColor(DESTAQUE);
        area.setBackground(SUPERFICIE);
        area.setSelectionColor(DESTAQUE_BORDA);
        area.setSelectedTextColor(TEXTO);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBorder(new EmptyBorder(9, 11, 9, 11));
    }

    private static Border bordaCampo(Color cor, int margemEsquerda) {
        return new CompoundBorder(
                new LineBorder(cor, 1, true),
                new EmptyBorder(9, margemEsquerda, 9, 12)
        );
    }

    public static JButton primario(String texto) {
        return new Botao(texto, null, DESTAQUE, DESTAQUE_ESCURO,
                Color.WHITE, null, true);
    }

    public static JButton primario(String texto, Icon icone) {
        return new Botao(texto, icone, DESTAQUE, DESTAQUE_ESCURO,
                Color.WHITE, null, true);
    }

    public static JButton secundario(String texto) {
        return new Botao(texto, null, SUPERFICIE, HOVER,
                TEXTO, BORDA, false);
    }

    public static JButton secundario(String texto, Icon icone) {
        return new Botao(texto, icone, SUPERFICIE, HOVER,
                TEXTO, BORDA, false);
    }

    public static JButton perigo(String texto) {
        return new Botao(texto, null, PERIGO_SUAVE, PERIGO_HOVER,
                PERIGO, new Color(0xFECACA), false);
    }

    public static JButton perigo(String texto, Icon icone) {
        return new Botao(texto, icone, PERIGO_SUAVE, PERIGO_HOVER,
                PERIGO, new Color(0xFECACA), false);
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

    public static JButton botaoIcone(Icon icone, String dica) {
        return new BotaoIcone(icone, dica);
    }

    public static CampoBusca campoBusca(String dica) {
        return new CampoBusca(dica);
    }

    public static PainelArredondado cartao(LayoutManager layout, int padding) {
        return new PainelArredondado(layout, SUPERFICIE, BORDA, 18, padding);
    }

    public static PainelArredondado campoCartao(LayoutManager layout, int padding) {
        return new PainelArredondado(layout, SUPERFICIE_SUAVE, BORDA, 12, padding);
    }

    public static JPanel separador() {
        JPanel linha = new JPanel();
        linha.setBackground(BORDA);
        linha.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        linha.setPreferredSize(new Dimension(10, 1));
        linha.setMinimumSize(new Dimension(10, 1));
        linha.setAlignmentX(Component.LEFT_ALIGNMENT);
        return linha;
    }

    /**
     * Aplica uma barra de rolagem fina e discreta ao painel.
     */
    public static void estilizarBarra(JScrollPane rolagem) {
        estilizarBarra(rolagem.getVerticalScrollBar());
        estilizarBarra(rolagem.getHorizontalScrollBar());
    }

    private static void estilizarBarra(JScrollBar barra) {
        barra.setUI(new BarraRolagemUI());
        barra.setOpaque(false);
        barra.setUnitIncrement(18);
        barra.setPreferredSize(new Dimension(10, 10));
        barra.setBorder(null);
    }

    /**
     * Menu de contexto com a mesma linguagem visual dos cartões.
     */
    public static JPopupMenu menu() {
        JPopupMenu menu = new JPopupMenu();
        menu.setUI(new BasicPopupMenuUI());
        menu.setOpaque(true);
        menu.setBackground(SUPERFICIE);
        menu.setBorder(new CompoundBorder(
                new LineBorder(BORDA, 1, true),
                new EmptyBorder(5, 5, 5, 5)
        ));
        return menu;
    }

    public static JMenuItem itemMenu(String texto, Icon icone, boolean perigo) {
        return new ItemMenu(texto, icone, perigo);
    }

    /**
     * Separador fino para os menus de contexto.
     */
    public static JComponent separadorMenu() {
        JPanel linha = new JPanel(new BorderLayout());
        linha.setOpaque(false);
        linha.setBorder(new EmptyBorder(4, 10, 4, 10));
        linha.setMaximumSize(new Dimension(Integer.MAX_VALUE, 9));

        JPanel traco = new JPanel();
        traco.setBackground(BORDA);
        traco.setPreferredSize(new Dimension(0, 1));
        linha.add(traco, BorderLayout.CENTER);
        return linha;
    }

    public static Icon iconeEscudo(int tamanho, Color cor) {
        return Icones.escudo(tamanho, cor);
    }

    public static BufferedImage criarImagemIcone() {
        BufferedImage imagem = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = imagem.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(DESTAQUE);
        g2.fillRoundRect(0, 0, 64, 64, 18, 18);
        Icones.escudoPreenchido(42, Color.WHITE).paintIcon(null, g2, 11, 11);
        g2.dispose();
        return imagem;
    }

    public static Window janelaDe(Component componente) {
        if (componente == null) {
            return null;
        }

        if (componente instanceof Window) {
            return (Window) componente;
        }

        return SwingUtilities.getWindowAncestor(componente);
    }

    public static void erro(Component pai, String mensagem) {
        DialogoMensagem.erro(pai, "PassGuardian", mensagem);
    }

    public static void info(Component pai, String mensagem) {
        DialogoMensagem.info(pai, "PassGuardian", mensagem);
    }

    public static boolean confirmar(Component pai, String mensagem, String titulo) {
        return DialogoMensagem.confirmar(
                pai, titulo, mensagem, "Confirmar", false);
    }

    public static boolean confirmarPerigo(Component pai, String mensagem,
                                          String titulo, String rotuloConfirmar) {
        return DialogoMensagem.confirmar(
                pai, titulo, mensagem, rotuloConfirmar, true);
    }

    public static String solicitarTexto(Component pai, String mensagem,
                                        String titulo, String valorInicial) {
        return DialogoEntrada.solicitar(pai, titulo, mensagem, valorInicial);
    }

    /**
     * Painel branco com cantos arredondados e borda suave.
     */
    public static final class PainelArredondado extends JPanel {

        private final Color corFundo;
        private final Color corBorda;
        private final int raio;

        private PainelArredondado(LayoutManager layout, Color corFundo,
                                  Color corBorda, int raio, int padding) {
            super(layout);
            this.corFundo = corFundo;
            this.corBorda = corBorda;
            this.raio = raio;
            setOpaque(false);
            setBorder(new EmptyBorder(padding, padding, padding, padding));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(corFundo);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, raio, raio);

            if (corBorda != null) {
                g2.setColor(corBorda);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, raio, raio);
            }

            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Botão arredondado com cores próprias, independente do look and feel.
     */
    public static final class Botao extends JButton {

        private final Color fundo;
        private final Color hover;
        private final Color corTexto;
        private final Color corBorda;
        private final boolean preenchido;

        private Botao(String rotulo, Icon icone, Color fundo, Color hover,
                      Color corTexto, Color corBorda, boolean preenchido) {
            super(rotulo, icone);
            this.fundo = fundo;
            this.hover = hover;
            this.corTexto = corTexto;
            this.corBorda = corBorda;
            this.preenchido = preenchido;

            setFont(fonte(13, Font.BOLD));
            setForeground(corTexto);
            setIconTextGap(8);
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
                cor = new Color(0xE2E8F0);
            } else if (getModel().isPressed()) {
                cor = escurecer(hover);
            } else if (getModel().isRollover()) {
                cor = hover;
            } else {
                cor = fundo;
            }

            g2.setColor(cor);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);

            if (!preenchido && corBorda != null) {
                g2.setColor(isEnabled() ? corBorda : BORDA);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            }

            if (isFocusOwner() && isEnabled()) {
                g2.setColor(new Color(DESTAQUE.getRed(), DESTAQUE.getGreen(),
                        DESTAQUE.getBlue(), 80));
                g2.setStroke(new BasicStroke(2f));
                g2.drawRoundRect(2, 2, getWidth() - 5, getHeight() - 5, 10, 10);
            }

            g2.dispose();
            setForeground(isEnabled() ? corTexto : TEXTO_SUAVE);
            super.paintComponent(g);
        }

        private static Color escurecer(Color cor) {
            return new Color(
                    Math.max(0, cor.getRed() - 16),
                    Math.max(0, cor.getGreen() - 16),
                    Math.max(0, cor.getBlue() - 16)
            );
        }
    }

    /**
     * Botão quadrado, apenas com ícone, usado em ações rápidas.
     */
    public static final class BotaoIcone extends JButton {

        private BotaoIcone(Icon icone, String dica) {
            super(icone);
            setToolTipText(dica);
            setPreferredSize(new Dimension(36, 36));
            setMinimumSize(new Dimension(36, 36));
            setMaximumSize(new Dimension(36, 36));
            setBorder(new EmptyBorder(8, 8, 8, 8));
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

            if (!isEnabled()) {
                g2.setColor(new Color(0xF1F5F9));
            } else if (getModel().isPressed()) {
                g2.setColor(new Color(0xE0E7FF));
            } else if (getModel().isRollover()) {
                g2.setColor(DESTAQUE_SUAVE);
            } else {
                g2.setColor(SUPERFICIE);
            }

            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            g2.setColor(isEnabled() ? BORDA : new Color(0xEDF2F7));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Campo de busca com lupa, texto de dica e botão para limpar.
     */
    public static final class CampoBusca extends JTextField {

        private final String dica;

        private CampoBusca(String dica) {
            super(22);
            this.dica = dica;

            setFont(fonte(13, Font.PLAIN));
            setForeground(TEXTO);
            setCaretColor(DESTAQUE);
            setBackground(SUPERFICIE);
            setSelectionColor(DESTAQUE_BORDA);
            setSelectedTextColor(TEXTO);
            setBorder(new CompoundBorder(
                    new LineBorder(BORDA, 1, true),
                    new EmptyBorder(9, 36, 9, 34)
            ));
            setPreferredSize(new Dimension(240, 40));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

            addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    atualizarBorda(DESTAQUE);
                }

                @Override
                public void focusLost(FocusEvent e) {
                    atualizarBorda(BORDA);
                }
            });

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (clicouNoLimpar(e)) {
                        setText("");
                        requestFocusInWindow();
                    }
                }
            });

            addMouseMotionListener(new MouseMotionAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    setCursor(Cursor.getPredefinedCursor(
                            clicouNoLimpar(e) ? Cursor.HAND_CURSOR : Cursor.TEXT_CURSOR));
                }
            });
        }

        private void atualizarBorda(Color cor) {
            setBorder(new CompoundBorder(
                    new LineBorder(cor, 1, true),
                    new EmptyBorder(9, 36, 9, 34)
            ));
            repaint();
        }

        private boolean clicouNoLimpar(MouseEvent e) {
            return !getText().isEmpty() && e.getX() >= getWidth() - 30;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);

            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            int centro = getHeight() / 2;
            g2.setColor(TEXTO_SUAVE);
            g2.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND));
            g2.drawOval(13, centro - 7, 10, 10);
            g2.drawLine(21, centro + 1, 25, centro + 5);

            if (getText().isEmpty()) {
                g2.setFont(fonte(13, Font.PLAIN));
                g2.setColor(TEXTO_FRACO);
                FontMetrics medidas = g2.getFontMetrics();
                int linha = centro + (medidas.getAscent() - medidas.getDescent()) / 2;
                g2.drawString(dica, 36, linha);
            } else {
                g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND));
                int x = getWidth() - 22;
                g2.drawLine(x - 4, centro - 4, x + 4, centro + 4);
                g2.drawLine(x + 4, centro - 4, x - 4, centro + 4);
            }

            g2.dispose();
        }
    }

    /**
     * Avatar com a inicial do serviço e uma cor estável.
     */
    public static final class Avatar extends JComponent {

        private static final Color[][] PALETA = {
            {new Color(0xEEF2FF), new Color(0x4F46E5)},
            {new Color(0xECFEFF), new Color(0x0E7490)},
            {new Color(0xECFDF5), new Color(0x047857)},
            {new Color(0xFFF7ED), new Color(0xC2410C)},
            {new Color(0xFDF2F8), new Color(0xBE185D)},
            {new Color(0xF5F3FF), new Color(0x6D28D9)},
            {new Color(0xFEF2F2), new Color(0xB91C1C)},
            {new Color(0xF8FAFC), new Color(0x475569)}
        };

        private final int tamanho;
        private String nome = "";
        private Color fundo = PALETA[0][0];
        private Color corTexto = PALETA[0][1];

        public Avatar(int tamanho) {
            this.tamanho = tamanho;
            setOpaque(false);
            setPreferredSize(new Dimension(tamanho, tamanho));
            setMinimumSize(new Dimension(tamanho, tamanho));
            setMaximumSize(new Dimension(tamanho, tamanho));
        }

        public void setNome(String nome) {
            this.nome = nome == null ? "" : nome.trim();
            int indice = Math.abs(this.nome.toLowerCase(java.util.Locale.ROOT).hashCode())
                    % PALETA.length;
            this.fundo = PALETA[indice][0];
            this.corTexto = PALETA[indice][1];
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setColor(fundo);
            g2.fillRoundRect(0, 0, tamanho, tamanho,
                    Math.max(10, tamanho / 3), Math.max(10, tamanho / 3));

            String inicial = inicial();
            g2.setFont(fonte(Math.max(14, (int) (tamanho * 0.42)), Font.BOLD));
            g2.setColor(corTexto);
            FontMetrics medidas = g2.getFontMetrics();
            int x = (tamanho - medidas.stringWidth(inicial)) / 2;
            int y = (tamanho - medidas.getHeight()) / 2 + medidas.getAscent();
            g2.drawString(inicial, x, y);
            g2.dispose();
        }

        private String inicial() {
            for (int i = 0; i < nome.length(); i++) {
                char c = nome.charAt(i);

                if (Character.isLetterOrDigit(c)) {
                    return String.valueOf(Character.toUpperCase(c));
                }
            }

            return "?";
        }
    }

    /**
     * Item de menu desenhado pela aplicação para manter o contraste e o
     * espaçamento consistentes com o restante da interface.
     */
    private static final class ItemMenu extends JMenuItem {

        private final boolean perigo;

        private ItemMenu(String texto, Icon icone, boolean perigo) {
            super(texto, icone);
            this.perigo = perigo;

            setFont(fonte(13, Font.PLAIN));
            setForeground(perigo ? PERIGO : TEXTO);
            setBorder(new EmptyBorder(8, 10, 8, 22));
            setIconTextGap(10);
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

            if (getModel().isArmed() || getModel().isRollover()) {
                g2.setColor(perigo ? PERIGO_SUAVE : DESTAQUE_SUAVE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
            }

            java.awt.Insets margens = getInsets();
            int x = margens.left;
            Icon icone = getIcon();

            if (icone != null) {
                int y = (getHeight() - icone.getIconHeight()) / 2;
                icone.paintIcon(this, g2, x, y);
                x += icone.getIconWidth() + getIconTextGap();
            }

            g2.setFont(getFont());
            g2.setColor(isEnabled() ? getForeground() : TEXTO_FRACO);
            FontMetrics medidas = g2.getFontMetrics();
            int y = (getHeight() - medidas.getHeight()) / 2 + medidas.getAscent();
            g2.drawString(getText(), x, y);
            g2.dispose();
        }
    }

    /**
     * Barra de rolagem sem setas, com polegar arredondado e cores suaves.
     */
    public static final class BarraRolagemUI extends BasicScrollBarUI {

        @Override
        protected JButton createDecreaseButton(int orientation) {
            return botaoInvisivel();
        }

        @Override
        protected JButton createIncreaseButton(int orientation) {
            return botaoInvisivel();
        }

        private JButton botaoInvisivel() {
            JButton botao = new JButton();
            Dimension zero = new Dimension(0, 0);
            botao.setPreferredSize(zero);
            botao.setMinimumSize(zero);
            botao.setMaximumSize(zero);
            botao.setFocusable(false);
            botao.setOpaque(false);
            botao.setBorder(null);
            return botao;
        }

        @Override
        protected void paintTrack(Graphics g, JComponent componente,
                                  Rectangle limites) {
            // A trilha fica transparente para combinar com o cartão.
        }

        @Override
        protected void paintThumb(Graphics g, JComponent componente,
                                  Rectangle limites) {
            if (limites.isEmpty() || !scrollbar.isEnabled()) {
                return;
            }

            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setColor(isThumbRollover() ? BORDA_FORTE : new Color(0xD7E0EA));
            g2.fillRoundRect(
                    limites.x + 2,
                    limites.y + 2,
                    Math.max(1, limites.width - 4),
                    Math.max(1, limites.height - 4),
                    8, 8
            );
            g2.dispose();
        }
    }

    /**
     * Pequeno painel usado para agrupar um ícone e um texto em diálogos.
     */
    public static JPanel linhaHorizontal(int espaco, Component... componentes) {
        JPanel linha = new JPanel(new FlowLayout(FlowLayout.LEFT, espaco, 0));
        linha.setOpaque(false);

        for (Component componente : componentes) {
            linha.add(componente);
        }

        return linha;
    }

    public static Border bordaSuave() {
        return BorderFactory.createLineBorder(BORDA, 1, true);
    }
}

package br.com.passwarriors.passguardian.visao.swing;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.KeyboardFocusManager;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.security.GeneralSecurityException;
import java.sql.SQLException;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;

import javax.swing.AbstractAction;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.JTextComponent;

import br.com.passwarriors.passguardian.controle.PassGuardianController;
import br.com.passwarriors.passguardian.modelo.Senha;
import br.com.passwarriors.passguardian.seguranca.VerificadorVazamentos;

/**
 * Tela principal do cofre em layout mestre-detalhe.
 *
 * <p>A lista fica à esquerda e os detalhes da senha selecionada aparecem à
 * direita. As ações cotidianas — copiar login, revelar ou copiar a senha,
 * editar, verificar vazamento e excluir — ficam junto do item selecionado,
 * evitando uma barra de ferramentas carregada.</p>
 */
@SuppressWarnings({"serial", "this-escape"})
public final class PainelSenhas extends JPanel {

    private static final String SENHA_OCULTA = "\u2022\u2022\u2022\u2022\u2022\u2022"
            + "\u2022\u2022\u2022\u2022\u2022\u2022";
    private static final int SEGUNDOS_REVELACAO = 20;
    private static final int SEGUNDOS_CLIPBOARD = 30;
    private static final int ALTURA_LINHA = 68;

    private final PassGuardianController controller;
    private final Runnable aoFechar;
    private final VerificadorVazamentos verificador = new VerificadorVazamentos();

    private final List<Senha> senhas = new ArrayList<>();
    private final List<LinhaSenha> linhas = new ArrayList<>();

    private final EstiloSwing.CampoBusca busca =
            EstiloSwing.campoBusca("Buscar serviço ou login...");
    private final JPanel lista = new JPanel();
    private final CardLayout cartoesLista = new CardLayout();
    private final JPanel areaLista = new JPanel(cartoesLista);
    private final JPanel vazioLista = new JPanel(new GridBagLayout());

    private final JPanel areaDetalhe = new JPanel(new BorderLayout());
    private final JScrollPane rolagemDetalhe = new JScrollPane(areaDetalhe);

    private final JLabel contador = new JLabel();
    private final JLabel status = new JLabel();
    private final JLabel saudacao = new JLabel("Olá");
    private final EstiloSwing.Avatar avatar = new EstiloSwing.Avatar(36);
    private final JButton adicionar = EstiloSwing.primario(
            "Nova senha", Icones.mais(16, Color.WHITE));
    private final JButton sair = EstiloSwing.botaoIcone(
            Icones.sair(18, EstiloSwing.TEXTO_SUAVE), "Sair do PassGuardian");

    private final Timer autoOcultar;
    private final Timer limparClipboard;

    private Senha selecionada;
    private String senhaRevelada;
    private String senhaCopiada;
    private boolean consultandoVazamento;

    private JLabel senhaExibida;
    private JButton botaoOlho;

    public PainelSenhas(PassGuardianController controller, Runnable aoFechar) {
        this.controller = controller;
        this.aoFechar = aoFechar;

        autoOcultar = new Timer(SEGUNDOS_REVELACAO * 1000, e -> ocultarSenha(true));
        autoOcultar.setRepeats(false);

        limparClipboard = new Timer(SEGUNDOS_CLIPBOARD * 1000,
                e -> limparClipboard());
        limparClipboard.setRepeats(false);

        setLayout(new BorderLayout());
        setBackground(EstiloSwing.FUNDO);

        add(criarCabecalho(), BorderLayout.NORTH);
        add(criarCorpo(), BorderLayout.CENTER);
        add(criarRodape(), BorderLayout.SOUTH);

        configurarEventos();
        atualizarTudo();
    }

    private JPanel criarCabecalho() {
        JPanel cabecalho = new JPanel(new BorderLayout(20, 0));
        cabecalho.setBackground(EstiloSwing.SUPERFICIE);
        cabecalho.setBorder(new CompoundBorder(
                new MatteBorder(0, 0, 1, 0, EstiloSwing.BORDA),
                new EmptyBorder(14, 24, 14, 24)
        ));

        JPanel marca = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        marca.setOpaque(false);

        JLabel logo = new JLabel(Icones.escudoPreenchido(36, EstiloSwing.DESTAQUE));
        logo.setVerticalAlignment(JLabel.CENTER);

        JPanel nome = new JPanel();
        nome.setOpaque(false);
        nome.setLayout(new BoxLayout(nome, BoxLayout.Y_AXIS));

        JLabel titulo = EstiloSwing.titulo(
                "PassGuardian", 18, EstiloSwing.TEXTO);
        titulo.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel slogan = EstiloSwing.texto(
                "Seu cofre de senhas", 11, EstiloSwing.TEXTO_SUAVE);
        slogan.setAlignmentX(Component.LEFT_ALIGNMENT);

        nome.add(titulo);
        nome.add(Box.createVerticalStrut(1));
        nome.add(slogan);

        marca.add(logo);
        marca.add(nome);

        JPanel usuario = new JPanel(new BorderLayout(9, 0));
        usuario.setOpaque(false);
        avatar.setNome("");

        JPanel dadosUsuario = new JPanel();
        dadosUsuario.setOpaque(false);
        dadosUsuario.setLayout(new BoxLayout(dadosUsuario, BoxLayout.Y_AXIS));

        saudacao.setFont(EstiloSwing.fonte(12, Font.BOLD));
        saudacao.setForeground(EstiloSwing.TEXTO);
        saudacao.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel sessao = EstiloSwing.texto(
                "Sessão local", 11, EstiloSwing.TEXTO_SUAVE);
        sessao.setAlignmentX(Component.LEFT_ALIGNMENT);

        dadosUsuario.add(saudacao);
        dadosUsuario.add(Box.createVerticalStrut(1));
        dadosUsuario.add(sessao);

        usuario.add(avatar, BorderLayout.WEST);
        usuario.add(dadosUsuario, BorderLayout.CENTER);

        adicionar.setToolTipText("Adicionar senha (Ctrl+N)");
        sair.addActionListener(e -> {
            if (aoFechar != null) {
                aoFechar.run();
            }
        });

        JPanel direita = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        direita.setOpaque(false);
        direita.add(usuario);
        direita.add(adicionar);
        direita.add(sair);

        cabecalho.add(marca, BorderLayout.WEST);
        cabecalho.add(direita, BorderLayout.EAST);
        return cabecalho;
    }

    private JPanel criarCorpo() {
        JPanel corpo = new JPanel(new BorderLayout());
        corpo.setBackground(EstiloSwing.FUNDO);
        corpo.add(criarPainelLista(), BorderLayout.WEST);
        corpo.add(criarPainelDetalhe(), BorderLayout.CENTER);
        return corpo;
    }

    private JPanel criarPainelLista() {
        JPanel painel = new JPanel(new BorderLayout());
        painel.setBackground(EstiloSwing.SUPERFICIE);
        painel.setPreferredSize(new Dimension(372, 0));
        painel.setBorder(new MatteBorder(0, 0, 0, 1, EstiloSwing.BORDA));

        JPanel topo = new JPanel();
        topo.setOpaque(false);
        topo.setLayout(new BoxLayout(topo, BoxLayout.Y_AXIS));
        topo.setBorder(new EmptyBorder(22, 22, 14, 22));

        JLabel titulo = EstiloSwing.titulo(
                "Minhas senhas", 19, EstiloSwing.TEXTO);
        titulo.setAlignmentX(Component.LEFT_ALIGNMENT);

        contador.setFont(EstiloSwing.fonte(12, Font.PLAIN));
        contador.setForeground(EstiloSwing.TEXTO_SUAVE);
        contador.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel linhaBusca = new JPanel(new BorderLayout());
        linhaBusca.setOpaque(false);
        linhaBusca.setAlignmentX(Component.LEFT_ALIGNMENT);
        linhaBusca.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        linhaBusca.add(busca, BorderLayout.CENTER);

        topo.add(titulo);
        topo.add(Box.createVerticalStrut(3));
        topo.add(contador);
        topo.add(Box.createVerticalStrut(16));
        topo.add(linhaBusca);

        lista.setLayout(new BoxLayout(lista, BoxLayout.Y_AXIS));
        lista.setBackground(EstiloSwing.SUPERFICIE);
        lista.setBorder(new EmptyBorder(6, 10, 10, 10));

        JScrollPane rolagem = new JScrollPane(lista);
        rolagem.setBorder(null);
        rolagem.setBackground(EstiloSwing.SUPERFICIE);
        rolagem.getViewport().setBackground(EstiloSwing.SUPERFICIE);
        rolagem.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        rolagem.getVerticalScrollBar().setUnitIncrement(16);
        EstiloSwing.estilizarBarra(rolagem);

        areaLista.setBackground(EstiloSwing.SUPERFICIE);
        areaLista.add(rolagem, "lista");
        areaLista.add(vazioLista, "vazio");

        painel.add(topo, BorderLayout.NORTH);
        painel.add(areaLista, BorderLayout.CENTER);
        return painel;
    }

    private JPanel criarPainelDetalhe() {
        JPanel painel = new JPanel(new BorderLayout());
        painel.setBackground(EstiloSwing.FUNDO);
        painel.setBorder(new EmptyBorder(20, 20, 20, 20));

        areaDetalhe.setOpaque(false);
        areaDetalhe.setLayout(new BorderLayout());

        rolagemDetalhe.setBorder(null);
        rolagemDetalhe.setOpaque(false);
        rolagemDetalhe.getViewport().setOpaque(false);
        rolagemDetalhe.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        rolagemDetalhe.getVerticalScrollBar().setUnitIncrement(16);
        EstiloSwing.estilizarBarra(rolagemDetalhe);

        painel.add(rolagemDetalhe, BorderLayout.CENTER);
        return painel;
    }

    private JPanel criarRodape() {
        status.setFont(EstiloSwing.fonte(12, Font.PLAIN));
        status.setForeground(EstiloSwing.TEXTO_SUAVE);

        JLabel seguranca = new JLabel("Protegido com AES-256-GCM");
        seguranca.setFont(EstiloSwing.fonte(11, Font.PLAIN));
        seguranca.setForeground(EstiloSwing.TEXTO_FRACO);
        seguranca.setIcon(Icones.cadeado(13, EstiloSwing.SUCESSO));
        seguranca.setIconTextGap(6);

        JPanel rodape = new JPanel(new BorderLayout(16, 0));
        rodape.setBackground(EstiloSwing.SUPERFICIE);
        rodape.setBorder(new CompoundBorder(
                new MatteBorder(1, 0, 0, 0, EstiloSwing.BORDA),
                new EmptyBorder(9, 24, 9, 24)
        ));
        rodape.add(status, BorderLayout.CENTER);
        rodape.add(seguranca, BorderLayout.EAST);
        return rodape;
    }

    private void configurarEventos() {
        adicionar.addActionListener(e -> adicionar());

        busca.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                filtroAlterado();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                filtroAlterado();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                filtroAlterado();
            }
        });

        busca.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "limpar");
        busca.getActionMap().put("limpar", acao(() -> busca.setText("")));

        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(
                KeyStroke.getKeyStroke(KeyEvent.VK_N, InputEvent.CTRL_DOWN_MASK),
                "nova-senha");
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(
                KeyStroke.getKeyStroke(KeyEvent.VK_F, InputEvent.CTRL_DOWN_MASK),
                "buscar");
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(
                KeyStroke.getKeyStroke(KeyEvent.VK_F2, 0), "editar");
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(
                KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0), "excluir");
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(
                KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "mostrar-senha");
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(
                KeyStroke.getKeyStroke(KeyEvent.VK_DOWN, 0), "proxima-senha");
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(
                KeyStroke.getKeyStroke(KeyEvent.VK_UP, 0), "senha-anterior");
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "limpar-busca");

        getActionMap().put("nova-senha", acao(this::adicionar));
        getActionMap().put("buscar", acao(this::focarBusca));
        getActionMap().put("editar", acao(() -> {
            if (selecionada != null) {
                editarSenha(selecionada);
            }
        }));
        getActionMap().put("excluir", acao(() -> {
            if (selecionada != null) {
                excluirSenha(selecionada);
            }
        }));
        getActionMap().put("mostrar-senha", acao(this::alternarSenhaComEnter));
        getActionMap().put("proxima-senha", acao(() -> moverSelecao(1)));
        getActionMap().put("senha-anterior", acao(() -> moverSelecao(-1)));
        getActionMap().put("limpar-busca", acao(() -> busca.setText("")));
    }

    /**
     * Recarrega a lista de senhas do usuário autenticado.
     */
    public void carregarDados() {
        int idAnterior = selecionada == null ? -1 : selecionada.getId();

        try {
            List<Senha> carregadas = new ArrayList<>(controller.listarSenhas());
            carregadas.sort(Comparator.comparing(
                    senha -> normalizar(senha.getServico())));

            senhas.clear();
            senhas.addAll(carregadas);

            selecionada = encontrarPorId(idAnterior);

            if (selecionada == null && !senhas.isEmpty()) {
                selecionada = senhas.get(0);
            }

            atualizarTudo();
            definirStatus(statusPadrao(), EstiloSwing.TEXTO_SUAVE);
        } catch (SQLException e) {
            EstiloSwing.erro(this,
                    "Não foi possível carregar as senhas.\n\n" + e.getMessage());
        }
    }

    /**
     * Limpa os dados exibidos ao encerrar a sessão.
     */
    public void limpar() {
        autoOcultar.stop();
        limparClipboard();
        limparClipboard.stop();
        senhas.clear();
        linhas.clear();
        selecionada = null;
        senhaRevelada = null;
        consultandoVazamento = false;
        busca.setText("");
        atualizarTudo();
        definirStatus("Cofre fechado.", EstiloSwing.TEXTO_SUAVE);
    }

    public void definirUsuario(String nome) {
        String completo = nome == null || nome.trim().isEmpty()
                ? "Perfil local" : nome.trim();
        String exibicao = completo.length() > 28
                ? completo.substring(0, 27) + "\u2026"
                : completo;

        saudacao.setText("Olá, " + exibicao);
        saudacao.setToolTipText(completo);
        avatar.setNome(completo);
    }

    public void focarBusca() {
        SwingUtilities.invokeLater(busca::requestFocusInWindow);
    }

    private void atualizarTudo() {
        atualizarLista();
    }

    private void filtroAlterado() {
        atualizarLista();

        if (busca.getText().trim().isEmpty()) {
            definirStatus(statusPadrao(), EstiloSwing.TEXTO_SUAVE);
        } else if (linhas.isEmpty()) {
            definirStatus("Nenhuma senha encontrada para esta busca.",
                    EstiloSwing.TEXTO_SUAVE);
        } else {
            definirStatus(linhas.size() + (linhas.size() == 1
                    ? " resultado encontrado."
                    : " resultados encontrados."), EstiloSwing.TEXTO_SUAVE);
        }
    }

    private void atualizarLista() {
        List<Senha> visiveis = filtrar();

        limparRevelacao();

        if (selecionada == null || !contem(visiveis, selecionada.getId())) {
            selecionada = visiveis.isEmpty() ? null : visiveis.get(0);
        }

        linhas.clear();
        lista.removeAll();

        for (Senha senha : visiveis) {
            LinhaSenha linha = new LinhaSenha(senha);
            linhas.add(linha);
            lista.add(linha);
            lista.add(Box.createVerticalStrut(2));
        }

        lista.add(Box.createVerticalGlue());
        atualizarContador(visiveis.size());

        if (visiveis.isEmpty()) {
            configurarVazio(!senhas.isEmpty() && !busca.getText().trim().isEmpty());
            cartoesLista.show(areaLista, "vazio");
        } else {
            cartoesLista.show(areaLista, "lista");
        }

        lista.revalidate();
        lista.repaint();
        atualizarDetalhe();
    }

    private void atualizarDetalhe() {
        areaDetalhe.removeAll();

        if (selecionada == null) {
            areaDetalhe.add(criarPlaceholder(), BorderLayout.CENTER);
        } else {
            areaDetalhe.add(criarCartaoDetalhe(selecionada), BorderLayout.CENTER);
        }

        areaDetalhe.revalidate();
        areaDetalhe.repaint();
        SwingUtilities.invokeLater(() -> rolagemDetalhe.getViewport()
                .setViewPosition(new Point(0, 0)));
    }

    private JPanel criarPlaceholder() {
        JPanel cartao = EstiloSwing.cartao(new GridBagLayout(), 24);

        JPanel centro = new JPanel();
        centro.setOpaque(false);
        centro.setLayout(new BoxLayout(centro, BoxLayout.Y_AXIS));

        JLabel icone = new JLabel(Icones.escudo(58, EstiloSwing.DESTAQUE_BORDA));
        icone.setAlignmentX(Component.CENTER_ALIGNMENT);

        boolean vazio = senhas.isEmpty();
        JLabel titulo = EstiloSwing.titulo(
                vazio ? "Comece pelo primeiro acesso" : "Nada encontrado",
                18, EstiloSwing.TEXTO);
        titulo.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel texto = new JLabel(vazio
                ? "Use o botão Nova senha para guardar o primeiro acesso."
                : "Ajuste a busca para encontrar uma senha.");
        texto.setFont(EstiloSwing.fonte(12, Font.PLAIN));
        texto.setForeground(EstiloSwing.TEXTO_SUAVE);
        texto.setAlignmentX(Component.CENTER_ALIGNMENT);

        centro.add(icone);
        centro.add(Box.createVerticalStrut(18));
        centro.add(titulo);
        centro.add(Box.createVerticalStrut(7));
        centro.add(texto);

        cartao.add(centro, new GridBagConstraints());
        return cartao;
    }

    private JPanel criarCartaoDetalhe(Senha registro) {
        JPanel cartao = EstiloSwing.cartao(new BorderLayout(0, 18), 28);

        JPanel topo = new JPanel(new BorderLayout(16, 0));
        topo.setOpaque(false);

        EstiloSwing.Avatar avatarServico = new EstiloSwing.Avatar(64);
        avatarServico.setNome(registro.getServico());

        JPanel titulos = new JPanel();
        titulos.setOpaque(false);
        titulos.setLayout(new BoxLayout(titulos, BoxLayout.Y_AXIS));

        JLabel titulo = EstiloSwing.titulo(
                registro.getServico(), 24, EstiloSwing.TEXTO);
        titulo.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel login = EstiloSwing.texto(
                registro.getLogin(), 13, EstiloSwing.TEXTO_SUAVE);
        login.setAlignmentX(Component.LEFT_ALIGNMENT);

        titulos.add(titulo);
        titulos.add(Box.createVerticalStrut(4));
        titulos.add(login);

        JButton editar = EstiloSwing.secundario(
                "Editar", Icones.editar(16, EstiloSwing.TEXTO_SUAVE));
        editar.setToolTipText("Editar esta senha (F2)");
        editar.addActionListener(e -> editarSenha(registro));

        topo.add(avatarServico, BorderLayout.WEST);
        topo.add(titulos, BorderLayout.CENTER);
        topo.add(alinhar(editar), BorderLayout.EAST);

        JPanel corpo = new JPanel();
        corpo.setOpaque(false);
        corpo.setLayout(new BoxLayout(corpo, BoxLayout.Y_AXIS));

        corpo.add(EstiloSwing.rotuloSecao("Login"));
        corpo.add(Box.createVerticalStrut(7));
        corpo.add(criarCampoLogin(registro));
        corpo.add(Box.createVerticalStrut(18));

        corpo.add(EstiloSwing.rotuloSecao("Senha"));
        corpo.add(Box.createVerticalStrut(7));
        corpo.add(criarCampoSenha(registro));

        JLabel dica = new JLabel("A senha volta a ser ocultada em "
                + SEGUNDOS_REVELACAO + " segundos. Enter mostra ou oculta.");
        dica.setFont(EstiloSwing.fonte(11, Font.PLAIN));
        dica.setForeground(EstiloSwing.TEXTO_FRACO);
        dica.setAlignmentX(Component.LEFT_ALIGNMENT);
        corpo.add(Box.createVerticalStrut(6));
        corpo.add(dica);

        corpo.add(Box.createVerticalStrut(18));
        corpo.add(EstiloSwing.rotuloSecao("Observações"));
        corpo.add(Box.createVerticalStrut(7));
        corpo.add(criarObservacoes(registro));

        corpo.add(Box.createVerticalStrut(20));
        corpo.add(EstiloSwing.separador());
        corpo.add(Box.createVerticalStrut(16));

        JButton verificar = EstiloSwing.secundario(
                consultandoVazamento ? "Consultando..." : "Verificar vazamento",
                Icones.aviso(16, EstiloSwing.AVISO));
        verificar.setEnabled(!consultandoVazamento);
        verificar.setToolTipText(
                "Verificar se esta senha aparece em vazamentos públicos");
        verificar.addActionListener(e -> verificarVazamento(registro));

        JButton excluir = EstiloSwing.perigo(
                "Excluir", Icones.lixeira(16, EstiloSwing.PERIGO));
        excluir.setToolTipText("Excluir esta senha (Delete)");
        excluir.addActionListener(e -> excluirSenha(registro));

        JPanel esquerda = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        esquerda.setOpaque(false);
        esquerda.add(verificar);

        JPanel direita = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        direita.setOpaque(false);
        direita.add(excluir);

        JPanel acoes = new JPanel(new BorderLayout());
        acoes.setOpaque(false);
        acoes.setAlignmentX(Component.LEFT_ALIGNMENT);
        acoes.add(esquerda, BorderLayout.WEST);
        acoes.add(direita, BorderLayout.EAST);
        corpo.add(acoes);

        cartao.add(topo, BorderLayout.NORTH);
        cartao.add(corpo, BorderLayout.CENTER);

        return cartao;
    }

    private JPanel criarCampoLogin(Senha registro) {
        JPanel caixa = EstiloSwing.campoCartao(new BorderLayout(8, 0), 10);
        caixa.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));
        caixa.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel valor = new JLabel(registro.getLogin());
        valor.setFont(EstiloSwing.fonte(14, Font.PLAIN));
        valor.setForeground(EstiloSwing.TEXTO);

        JButton copiar = EstiloSwing.botaoIcone(
                Icones.copiar(18, EstiloSwing.TEXTO_SUAVE), "Copiar login");
        copiar.addActionListener(e -> copiarLogin(registro));

        caixa.add(valor, BorderLayout.CENTER);
        caixa.add(alinhar(copiar), BorderLayout.EAST);
        return caixa;
    }

    private JPanel criarCampoSenha(Senha registro) {
        JPanel linha = new JPanel(new BorderLayout(8, 0));
        linha.setOpaque(false);
        linha.setAlignmentX(Component.LEFT_ALIGNMENT);
        linha.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));

        JPanel caixa = EstiloSwing.campoCartao(new BorderLayout(), 10);
        caixa.setAlignmentX(Component.LEFT_ALIGNMENT);
        caixa.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        caixa.setPreferredSize(new Dimension(200, 44));

        senhaExibida = new JLabel(SENHA_OCULTA);
        senhaExibida.setFont(new Font(Font.MONOSPACED, Font.BOLD, 16));
        senhaExibida.setForeground(EstiloSwing.TEXTO_SUAVE);
        caixa.add(senhaExibida, BorderLayout.CENTER);

        botaoOlho = EstiloSwing.botaoIcone(
                Icones.olhoAberto(18, EstiloSwing.TEXTO_SUAVE), "Mostrar senha");
        botaoOlho.addActionListener(e -> alternarSenha());

        JButton copiar = EstiloSwing.botaoIcone(
                Icones.copiar(18, EstiloSwing.TEXTO_SUAVE), "Copiar senha");
        copiar.addActionListener(e -> copiarSenha(registro));

        JPanel acoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        acoes.setOpaque(false);
        acoes.setBorder(new EmptyBorder(5, 0, 5, 0));
        acoes.add(botaoOlho);
        acoes.add(copiar);

        linha.add(caixa, BorderLayout.CENTER);
        linha.add(acoes, BorderLayout.EAST);
        return linha;
    }

    private JPanel criarObservacoes(Senha registro) {
        String texto = registro.getObservacoes();

        if (texto == null || texto.trim().isEmpty()) {
            JLabel vazia = new JLabel("Nenhuma observação cadastrada.");
            vazia.setFont(EstiloSwing.fonte(13, Font.PLAIN));
            vazia.setForeground(EstiloSwing.TEXTO_FRACO);
            vazia.setAlignmentX(Component.LEFT_ALIGNMENT);
            vazia.setBorder(new EmptyBorder(4, 2, 4, 2));
            return this.embrulhar(vazia);
        }

        JTextArea area = new JTextArea(texto);
        area.setEditable(false);
        area.setFocusable(false);
        area.setOpaque(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(EstiloSwing.fonte(13, Font.PLAIN));
        area.setForeground(EstiloSwing.TEXTO);
        area.setBorder(new EmptyBorder(9, 11, 9, 11));

        JScrollPane rolagem = new JScrollPane(area);
        rolagem.setBorder(new LineBorder(EstiloSwing.BORDA, 1, true));
        rolagem.setBackground(EstiloSwing.SUPERFICIE_SUAVE);
        rolagem.getViewport().setBackground(EstiloSwing.SUPERFICIE_SUAVE);
        rolagem.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90));
        rolagem.setPreferredSize(new Dimension(200, 84));
        rolagem.setAlignmentX(Component.LEFT_ALIGNMENT);
        EstiloSwing.estilizarBarra(rolagem);
        return this.embrulhar(rolagem);
    }

    private JPanel alinhar(Component componente) {
        JPanel painel = new JPanel(new GridBagLayout());
        painel.setOpaque(false);
        painel.add(componente);
        return painel;
    }

    private JPanel embrulhar(JComponent componente) {
        JPanel painel = new JPanel(new BorderLayout());
        painel.setOpaque(false);
        painel.setAlignmentX(Component.LEFT_ALIGNMENT);
        int altura = Math.max(24, componente.getPreferredSize().height);
        painel.setMaximumSize(new Dimension(Integer.MAX_VALUE, altura));
        painel.add(componente, BorderLayout.CENTER);
        return painel;
    }

    private void configurarVazio(boolean buscaAtiva) {
        vazioLista.removeAll();
        vazioLista.setBackground(EstiloSwing.SUPERFICIE);

        JPanel centro = new JPanel();
        centro.setOpaque(false);
        centro.setLayout(new BoxLayout(centro, BoxLayout.Y_AXIS));

        JLabel icone = new JLabel(Icones.escudo(54, EstiloSwing.DESTAQUE_BORDA));
        icone.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel titulo = EstiloSwing.titulo(
                buscaAtiva ? "Nenhuma senha encontrada" : "Seu cofre está vazio",
                16, EstiloSwing.TEXTO);
        titulo.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel texto = new JLabel(buscaAtiva
                ? "Tente outro termo ou limpe a busca."
                : "Adicione sua primeira senha para começar.");
        texto.setFont(EstiloSwing.fonte(12, Font.PLAIN));
        texto.setForeground(EstiloSwing.TEXTO_SUAVE);
        texto.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton acao = buscaAtiva
                ? EstiloSwing.secundario("Limpar busca")
                : EstiloSwing.primario("Nova senha");
        acao.setAlignmentX(Component.CENTER_ALIGNMENT);
        acao.addActionListener(e -> {
            if (buscaAtiva) {
                busca.setText("");
                focarBusca();
            } else {
                adicionar();
            }
        });

        centro.add(icone);
        centro.add(Box.createVerticalStrut(14));
        centro.add(titulo);
        centro.add(Box.createVerticalStrut(6));
        centro.add(texto);
        centro.add(Box.createVerticalStrut(16));
        centro.add(acao);

        vazioLista.add(centro, new GridBagConstraints());
        vazioLista.revalidate();
        vazioLista.repaint();
    }

    private void atualizarContador(int visiveis) {
        int total = senhas.size();

        if (total == 0) {
            contador.setText("Nenhuma senha cadastrada");
        } else if (visiveis == total) {
            contador.setText(total + (total == 1 ? " senha" : " senhas"));
        } else {
            contador.setText(visiveis + " de " + total
                    + (total == 1 ? " senha" : " senhas"));
        }
    }

    private void atualizarSelecaoVisual() {
        for (LinhaSenha linha : linhas) {
            linha.atualizarEstado();
        }
    }

    private void selecionar(Senha senha) {
        if (senha == null) {
            return;
        }

        boolean mudou = selecionada == null || selecionada.getId() != senha.getId();
        selecionada = senha;

        if (mudou) {
            limparRevelacao();
            atualizarSelecaoVisual();
            atualizarDetalhe();
            definirStatus("Selecionada: " + senha.getServico(),
                    EstiloSwing.TEXTO_SUAVE);
        }
    }

    private void selecionarPorId(int id) {
        Senha encontrada = encontrarPorId(id);

        if (encontrada != null) {
            selecionada = encontrada;
            limparRevelacao();
            atualizarSelecaoVisual();
            atualizarDetalhe();
        }
    }

    private void selecionarPorServicoLogin(String servico, String login) {
        if (servico == null) {
            return;
        }

        for (Senha senha : senhas) {
            if (senha.getServico().equalsIgnoreCase(servico)
                    && (login == null || senha.getLogin().equalsIgnoreCase(login))) {
                selecionada = senha;
                limparRevelacao();
                atualizarSelecaoVisual();
                atualizarDetalhe();
                return;
            }
        }
    }

    private Senha encontrarPorId(int id) {
        for (Senha senha : senhas) {
            if (senha.getId() == id) {
                return senha;
            }
        }

        return null;
    }

    private List<Senha> filtrar() {
        String termo = normalizar(busca.getText());

        if (termo.isEmpty()) {
            return new ArrayList<>(senhas);
        }

        List<Senha> resultado = new ArrayList<>();

        for (Senha senha : senhas) {
            if (normalizar(senha.getServico()).contains(termo)
                    || normalizar(senha.getLogin()).contains(termo)
                    || normalizar(senha.getObservacoes()).contains(termo)) {
                resultado.add(senha);
            }
        }

        return resultado;
    }

    private boolean contem(List<Senha> lista, int id) {
        for (Senha senha : lista) {
            if (senha.getId() == id) {
                return true;
            }
        }

        return false;
    }

    private String mensagemInicial() {
        if (senhas.isEmpty()) {
            return "Seu cofre está vazio. Adicione a primeira senha.";
        }

        int total = senhas.size();
        return total + (total == 1 ? " senha no cofre." : " senhas no cofre.")
                + " Use as setas para navegar.";
    }

    private String statusPadrao() {
        if (selecionada != null) {
            return "Selecionada: " + selecionada.getServico();
        }

        return mensagemInicial();
    }

    private void definirStatus(String texto, Color cor) {
        status.setText(texto == null ? " " : texto);
        status.setForeground(cor);
    }

    private void adicionar() {
        DialogoSenha dialogo = new DialogoSenha(
                SwingUtilities.getWindowAncestor(this), controller, null);

        if (dialogo.mostrar()) {
            if (!busca.getText().trim().isEmpty()) {
                busca.setText("");
            }

            carregarDados();
            selecionarPorServicoLogin(dialogo.getServicoSalvo(), dialogo.getLoginSalvo());
            definirStatus("Senha guardada com sucesso.", EstiloSwing.SUCESSO);
        }
    }

    private void editarSenha(Senha senha) {
        if (senha == null) {
            return;
        }

        DialogoSenha dialogo = new DialogoSenha(
                SwingUtilities.getWindowAncestor(this), controller, senha);

        if (dialogo.mostrar()) {
            if (!busca.getText().trim().isEmpty()) {
                busca.setText("");
            }

            carregarDados();
            selecionarPorId(senha.getId());
            definirStatus("Senha atualizada com sucesso.", EstiloSwing.SUCESSO);
        }
    }

    private void excluirSenha(Senha senha) {
        if (senha == null) {
            return;
        }

        boolean confirmado = EstiloSwing.confirmarPerigo(
                this,
                "Excluir a senha de \"" + senha.getServico() + "\"?\n\n"
                + "Esta ação não pode ser desfeita.",
                "Excluir senha",
                "Excluir"
        );

        if (!confirmado) {
            return;
        }

        try {
            if (controller.excluirSenha(senha.getId())) {
                carregarDados();
                definirStatus("Senha excluída.", EstiloSwing.SUCESSO);
            } else {
                EstiloSwing.erro(this, "Não foi possível excluir a senha.");
            }
        } catch (SQLException e) {
            EstiloSwing.erro(this, "Erro ao excluir a senha: " + e.getMessage());
        }
    }

    private void alternarSenha() {
        if (selecionada == null || senhaExibida == null) {
            return;
        }

        if (senhaRevelada != null) {
            ocultarSenha(true);
            return;
        }

        try {
            senhaRevelada = controller.revelarSenha(selecionada.getId());
            senhaExibida.setForeground(EstiloSwing.DESTAQUE);
            senhaExibida.setText(senhaRevelada);
            atualizarBotaoOlho();
            autoOcultar.restart();
            definirStatus("Senha visível por " + SEGUNDOS_REVELACAO
                    + " segundos.", EstiloSwing.AVISO);
        } catch (IllegalArgumentException e) {
            definirStatus(e.getMessage(), EstiloSwing.PERIGO);
        } catch (SQLException | GeneralSecurityException e) {
            EstiloSwing.erro(this, "Erro ao revelar a senha: " + e.getMessage());
        }
    }

    private void alternarSenhaComEnter() {
        if (KeyboardFocusManager.getCurrentKeyboardFocusManager()
                .getFocusOwner() instanceof JTextComponent) {
            return;
        }

        alternarSenha();
    }

    private void moverSelecao(int passo) {
        List<Senha> visiveis = filtrar();

        if (visiveis.isEmpty()) {
            return;
        }

        int atual = -1;

        for (int i = 0; i < visiveis.size(); i++) {
            if (selecionada != null
                    && visiveis.get(i).getId() == selecionada.getId()) {
                atual = i;
                break;
            }
        }

        int proximo = atual < 0
                ? (passo > 0 ? 0 : visiveis.size() - 1)
                : Math.max(0, Math.min(visiveis.size() - 1, atual + passo));

        if (proximo == atual) {
            return;
        }

        selecionar(visiveis.get(proximo));

        if (proximo < linhas.size()) {
            lista.scrollRectToVisible(linhas.get(proximo).getBounds());
        }
    }

    private void ocultarSenha(boolean avisar) {
        autoOcultar.stop();
        senhaRevelada = null;

        if (senhaExibida != null) {
            senhaExibida.setForeground(EstiloSwing.TEXTO_SUAVE);
            senhaExibida.setText(SENHA_OCULTA);
        }

        atualizarBotaoOlho();

        if (avisar) {
            definirStatus("Senha ocultada novamente.", EstiloSwing.TEXTO_SUAVE);
        }
    }

    private void limparRevelacao() {
        autoOcultar.stop();
        senhaRevelada = null;

        if (senhaExibida != null) {
            senhaExibida.setForeground(EstiloSwing.TEXTO_SUAVE);
            senhaExibida.setText(SENHA_OCULTA);
        }
    }

    private void atualizarBotaoOlho() {
        if (botaoOlho == null) {
            return;
        }

        if (senhaRevelada == null) {
            botaoOlho.setIcon(Icones.olhoAberto(18, EstiloSwing.TEXTO_SUAVE));
            botaoOlho.setToolTipText("Mostrar senha (Enter)");
        } else {
            botaoOlho.setIcon(Icones.olhoFechado(18, EstiloSwing.DESTAQUE));
            botaoOlho.setToolTipText("Ocultar senha (Enter)");
        }
    }

    private void copiarLogin(Senha senha) {
        try {
            copiarParaClipboard(senha.getLogin());
            definirStatus("Login copiado para a área de transferência.",
                    EstiloSwing.SUCESSO);
        } catch (Exception e) {
            EstiloSwing.erro(this, "Não foi possível copiar o login.");
        }
    }

    private void copiarSenha(Senha senha) {
        try {
            String valor = senhaRevelada != null
                    && selecionada != null
                    && selecionada.getId() == senha.getId()
                    ? senhaRevelada
                    : controller.revelarSenha(senha.getId());

            senhaCopiada = valor;
            copiarParaClipboard(valor);
            limparClipboard.restart();
            definirStatus("Senha copiada. A área de transferência será limpa em "
                    + SEGUNDOS_CLIPBOARD + " segundos.", EstiloSwing.SUCESSO);
        } catch (IllegalArgumentException e) {
            definirStatus(e.getMessage(), EstiloSwing.PERIGO);
        } catch (SQLException | GeneralSecurityException e) {
            EstiloSwing.erro(this, "Erro ao copiar a senha: " + e.getMessage());
        }
    }

    private void copiarParaClipboard(String valor) {
        Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
        clipboard.setContents(new StringSelection(valor), null);
    }

    private void limparClipboard() {
        try {
            Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();

            if (senhaCopiada != null
                    && clipboard.isDataFlavorAvailable(DataFlavor.stringFlavor)
                    && senhaCopiada.equals(clipboard.getData(DataFlavor.stringFlavor))) {
                clipboard.setContents(new StringSelection(""), null);
                definirStatus("Área de transferência limpa.",
                        EstiloSwing.TEXTO_SUAVE);
            }
        } catch (Exception ignorada) {
            // Se o clipboard estiver indisponível, não há o que limpar.
        } finally {
            senhaCopiada = null;
        }
    }

    private void verificarVazamento(Senha senha) {
        if (senha == null || consultandoVazamento) {
            return;
        }

        boolean confirmado = EstiloSwing.confirmar(
                this,
                "Verificar se a senha de \"" + senha.getServico()
                + "\" já apareceu em vazamentos públicos?\n\n"
                + "A senha não é enviada. Apenas os 5 primeiros caracteres "
                + "do hash SHA-1 são consultados na API Pwned Passwords "
                + "(k-anonymity).",
                "Verificar vazamento"
        );

        if (!confirmado) {
            return;
        }

        String valor;

        try {
            valor = controller.revelarSenha(senha.getId());
        } catch (IllegalArgumentException e) {
            definirStatus(e.getMessage(), EstiloSwing.PERIGO);
            return;
        } catch (SQLException | GeneralSecurityException e) {
            EstiloSwing.erro(this, "Erro ao ler a senha: " + e.getMessage());
            return;
        }

        int id = senha.getId();
        String servico = senha.getServico();

        consultandoVazamento = true;
        ocultarSenha(false);
        atualizarDetalhe();
        definirStatus("Consultando o Pwned Passwords...", EstiloSwing.DESTAQUE);

        new SwingWorker<Long, Void>() {
            @Override
            protected Long doInBackground() throws Exception {
                return verificador.verificar(valor);
            }

            @Override
            protected void done() {
                consultandoVazamento = false;
                atualizarDetalhe();

                try {
                    long vazamentos = get();

                    if (vazamentos > 0) {
                        definirStatus("Senha encontrada em vazamentos públicos.",
                                EstiloSwing.PERIGO);

                        boolean substituir = DialogoVazamento.perguntarSubstituicao(
                                SwingUtilities.getWindowAncestor(PainelSenhas.this),
                                servico,
                                vazamentos
                        );

                        if (substituir) {
                            substituirSenha(id);
                        }

                        return;
                    }

                    definirStatus("Nenhum vazamento encontrado.",
                            EstiloSwing.SUCESSO);
                    DialogoVazamento.mostrarSemVazamentos(
                            SwingUtilities.getWindowAncestor(PainelSenhas.this),
                            servico
                    );
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    definirStatus("Consulta de vazamento interrompida.",
                            EstiloSwing.TEXTO_SUAVE);
                } catch (CancellationException e) {
                    definirStatus("Consulta de vazamento cancelada.",
                            EstiloSwing.TEXTO_SUAVE);
                } catch (ExecutionException e) {
                    Throwable causa = e.getCause();
                    String detalhe = causa == null || causa.getMessage() == null
                            ? "Tente novamente."
                            : causa.getMessage();

                    definirStatus("Não foi possível verificar o vazamento.",
                            EstiloSwing.PERIGO);
                    EstiloSwing.erro(PainelSenhas.this,
                            "Não foi possível consultar o Pwned Passwords.\n\n"
                            + detalhe);
                }
            }
        }.execute();
    }

    private void substituirSenha(int id) {
        try {
            String nova = controller.substituirSenhaPorAleatoria(id);

            carregarDados();
            selecionarPorId(id);
            definirStatus("Senha substituída por uma senha aleatória de "
                    + nova.length() + " caracteres.", EstiloSwing.SUCESSO);

            Senha atualizada = controller.buscarSenha(id);

            if (atualizada != null) {
                new DialogoMostrarSenha(
                        SwingUtilities.getWindowAncestor(this),
                        atualizada,
                        nova,
                        "Atualize a senha no serviço para concluir a substituição."
                ).setVisible(true);
            }
        } catch (IllegalArgumentException e) {
            EstiloSwing.info(this, e.getMessage());
        } catch (SQLException | GeneralSecurityException e) {
            EstiloSwing.erro(this,
                    "Não foi possível substituir a senha: " + e.getMessage());
        }
    }

    private void mostrarMenu(Senha senha, MouseEvent evento) {
        JPopupMenu menu = EstiloSwing.menu();

        JMenuItem abrir = EstiloSwing.itemMenu("Ver detalhes",
                Icones.escudo(16, EstiloSwing.TEXTO_SUAVE), false);
        abrir.addActionListener(e -> selecionar(senha));

        JMenuItem editar = EstiloSwing.itemMenu("Editar",
                Icones.editar(16, EstiloSwing.TEXTO_SUAVE), false);
        editar.addActionListener(e -> editarSenha(senha));

        JMenuItem copiarLogin = EstiloSwing.itemMenu("Copiar login",
                Icones.copiar(16, EstiloSwing.TEXTO_SUAVE), false);
        copiarLogin.addActionListener(e -> copiarLogin(senha));

        JMenuItem copiarSenha = EstiloSwing.itemMenu("Copiar senha",
                Icones.copiar(16, EstiloSwing.TEXTO_SUAVE), false);
        copiarSenha.addActionListener(e -> copiarSenha(senha));

        JMenuItem verificar = EstiloSwing.itemMenu("Verificar vazamento",
                Icones.aviso(16, EstiloSwing.AVISO), false);
        verificar.addActionListener(e -> verificarVazamento(senha));

        JMenuItem excluir = EstiloSwing.itemMenu("Excluir",
                Icones.lixeira(16, EstiloSwing.PERIGO), true);
        excluir.addActionListener(e -> excluirSenha(senha));

        menu.add(abrir);
        menu.add(EstiloSwing.separadorMenu());
        menu.add(editar);
        menu.add(copiarLogin);
        menu.add(copiarSenha);
        menu.add(verificar);
        menu.add(EstiloSwing.separadorMenu());
        menu.add(excluir);

        menu.show(evento.getComponent(), evento.getX(), evento.getY());
    }

    private static String normalizar(String texto) {
        if (texto == null) {
            return "";
        }

        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT)
                .trim();
    }

    private static AbstractAction acao(Runnable tarefa) {
        return new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                tarefa.run();
            }
        };
    }

    /**
     * Linha compacta da lista lateral.
     */
    private final class LinhaSenha extends JPanel {

        private final Senha senha;
        private boolean hover;

        private LinhaSenha(Senha senha) {
            this.senha = senha;

            setOpaque(false);
            setLayout(new BorderLayout(12, 0));
            setBorder(new EmptyBorder(9, 16, 9, 14));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, ALTURA_LINHA));
            setPreferredSize(new Dimension(200, ALTURA_LINHA));
            setMinimumSize(new Dimension(120, ALTURA_LINHA));
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText(senha.getServico() + " — " + senha.getLogin());

            EstiloSwing.Avatar avatarLinha = new EstiloSwing.Avatar(40);
            avatarLinha.setNome(senha.getServico());

            JPanel textos = new JPanel();
            textos.setOpaque(false);
            textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));

            JLabel servico = new JLabel(senha.getServico());
            servico.setFont(EstiloSwing.fonte(13, Font.BOLD));
            servico.setForeground(EstiloSwing.TEXTO);
            servico.setAlignmentX(Component.LEFT_ALIGNMENT);

            JLabel login = new JLabel(senha.getLogin());
            login.setFont(EstiloSwing.fonte(12, Font.PLAIN));
            login.setForeground(EstiloSwing.TEXTO_SUAVE);
            login.setAlignmentX(Component.LEFT_ALIGNMENT);

            textos.add(servico);
            textos.add(Box.createVerticalStrut(3));
            textos.add(login);

            JLabel seta = new JLabel(Icones.seta(16, EstiloSwing.TEXTO_FRACO));
            seta.setVerticalAlignment(JLabel.CENTER);

            add(avatarLinha, BorderLayout.WEST);
            add(textos, BorderLayout.CENTER);
            add(seta, BorderLayout.EAST);

            instalarEventos(this);
            getAccessibleContext().setAccessibleName(
                    senha.getServico() + ", login " + senha.getLogin());
        }

        private void instalarEventos(Component componente) {
            MouseAdapter ouvinte = new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    tratarClique(e);
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    tratarClique(e);
                }

                @Override
                public void mouseEntered(MouseEvent e) {
                    hover = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    SwingUtilities.invokeLater(() -> {
                        if (getMousePosition(true) == null) {
                            hover = false;
                            repaint();
                        }
                    });
                }
            };

            componente.addMouseListener(ouvinte);

            if (componente instanceof Container) {
                Container container = (Container) componente;

                for (Component filho : container.getComponents()) {
                    instalarEventos(filho);
                }
            }
        }

        private void tratarClique(MouseEvent e) {
            if (e.isPopupTrigger()) {
                selecionar(senha);
                mostrarMenu(senha, e);
                return;
            }

            if (!SwingUtilities.isLeftMouseButton(e)) {
                return;
            }

            selecionar(senha);

            if (e.getClickCount() == 2) {
                editarSenha(senha);
            }
        }

        private void atualizarEstado() {
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            boolean selecionadaAgora = selecionada != null
                    && selecionada.getId() == senha.getId();

            if (selecionadaAgora) {
                g2.setColor(EstiloSwing.SELECAO);
                g2.fillRoundRect(6, 3, getWidth() - 12, getHeight() - 6, 12, 12);
            } else if (hover) {
                g2.setColor(EstiloSwing.HOVER);
                g2.fillRoundRect(6, 3, getWidth() - 12, getHeight() - 6, 12, 12);
                g2.setColor(EstiloSwing.BORDA);
                g2.drawRoundRect(6, 3, getWidth() - 13, getHeight() - 7, 12, 12);
            }

            g2.dispose();
            super.paintComponent(g);
        }

        @Override
        public String toString() {
            return senha.getServico();
        }
    }
}

package br.com.passwarriors.passguardian.visao.swing;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.security.GeneralSecurityException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.regex.Pattern;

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
import javax.swing.JTable;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableRowSorter;

import br.com.passwarriors.passguardian.controle.PassGuardianController;
import br.com.passwarriors.passguardian.modelo.Senha;
import br.com.passwarriors.passguardian.seguranca.VerificadorVazamentos;

/**
 * Tela principal de gerenciamento de senhas.
 */
@SuppressWarnings({"serial", "this-escape"})
public class PainelSenhas extends JPanel {

    private final PassGuardianController controller;
    private final Runnable aoFechar;
    private final VerificadorVazamentos verificador = new VerificadorVazamentos();

    private final ModeloTabela modelo = new ModeloTabela();
    private final JTable tabela = new JTable(modelo);
    private final TableRowSorter<ModeloTabela> ordenador = new TableRowSorter<>(modelo);
    private final EstiloSwing.CampoBusca busca = EstiloSwing.campoBusca(
            "Buscar por serviço, login ou observação...");

    private final JLabel saudacao = new JLabel("Olá");
    private final Avatar avatar = new Avatar();
    private final JLabel status = new JLabel();
    private final JLabel contador = new JLabel();

    private final JButton adicionar = EstiloSwing.primario("Adicionar");
    private final JButton editar = EstiloSwing.secundario("Editar");
    private final JButton excluir = EstiloSwing.perigo("Excluir");
    private final JButton mostrar = EstiloSwing.secundario("Mostrar senha");
    private final JButton verificarVazamento =
            EstiloSwing.secundario("Verificar vazamento");

    private final CardLayout cartoesConteudo = new CardLayout();
    private final JPanel areaConteudo = new JPanel(cartoesConteudo);
    private final JLabel vazioTitulo = EstiloSwing.titulo(
            "Nenhuma senha ainda", 18, EstiloSwing.TEXTO);
    private final JLabel vazioTexto = new JLabel(
            "Adicione sua primeira senha para começar.");
    private final JButton vazioBotao = EstiloSwing.primario("Adicionar senha");

    private boolean modoLimparBusca;
    private boolean consultandoVazamento;

    public PainelSenhas(PassGuardianController controller, Runnable aoFechar) {
        this.controller = controller;
        this.aoFechar = aoFechar;

        setLayout(new BorderLayout());
        setBackground(EstiloSwing.FUNDO);

        add(criarCabecalho(), BorderLayout.NORTH);
        add(criarCorpo(), BorderLayout.CENTER);
        add(criarRodape(), BorderLayout.SOUTH);

        configurarTabela();
        configurarEventos();
        atualizarTudo();
    }

    private JPanel criarCabecalho() {
        JPanel cabecalho = new JPanel(new BorderLayout(16, 0));
        cabecalho.setBackground(EstiloSwing.SUPERFICIE);
        cabecalho.setBorder(new CompoundBorder(
                new MatteBorder(0, 0, 1, 0, EstiloSwing.BORDA),
                new EmptyBorder(18, 28, 18, 28)
        ));

        JPanel titulos = new JPanel();
        titulos.setOpaque(false);
        titulos.setLayout(new BoxLayout(titulos, BoxLayout.Y_AXIS));

        JLabel titulo = EstiloSwing.titulo("Minhas senhas", 24,
                EstiloSwing.PRIMARIA);
        titulo.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitulo = new JLabel("Gerencie as senhas do seu cofre.");
        subtitulo.setFont(EstiloSwing.fonte(13, Font.PLAIN));
        subtitulo.setForeground(EstiloSwing.TEXTO_SUAVE);
        subtitulo.setAlignmentX(Component.LEFT_ALIGNMENT);

        titulos.add(titulo);
        titulos.add(Box.createVerticalStrut(3));
        titulos.add(subtitulo);

        saudacao.setFont(EstiloSwing.fonte(13, Font.BOLD));
        saudacao.setForeground(EstiloSwing.TEXTO);

        JPanel usuario = new JPanel();
        usuario.setOpaque(false);
        usuario.setLayout(new BoxLayout(usuario, BoxLayout.Y_AXIS));

        JLabel sessao = new JLabel("Sessão local");
        sessao.setFont(EstiloSwing.fonte(11, Font.PLAIN));
        sessao.setForeground(EstiloSwing.TEXTO_SUAVE);

        saudacao.setAlignmentX(Component.LEFT_ALIGNMENT);
        sessao.setAlignmentX(Component.LEFT_ALIGNMENT);
        usuario.add(saudacao);
        usuario.add(Box.createVerticalStrut(2));
        usuario.add(sessao);

        JButton sair = EstiloSwing.secundario("Fechar");
        sair.addActionListener(e -> {
            if (aoFechar != null) {
                aoFechar.run();
            }
        });

        JPanel direita = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        direita.setOpaque(false);
        direita.add(avatar);
        direita.add(usuario);
        direita.add(Box.createHorizontalStrut(4));
        direita.add(sair);

        cabecalho.add(titulos, BorderLayout.WEST);
        cabecalho.add(direita, BorderLayout.EAST);
        return cabecalho;
    }

    private JPanel criarCorpo() {
        JPanel corpo = new JPanel(new BorderLayout(0, 16));
        corpo.setOpaque(false);
        corpo.setBorder(new EmptyBorder(20, 28, 10, 28));
        corpo.add(criarBarraFerramentas(), BorderLayout.NORTH);
        corpo.add(criarAreaConteudo(), BorderLayout.CENTER);
        return corpo;
    }

    private JPanel criarBarraFerramentas() {
        busca.setPreferredSize(new Dimension(280, 40));
        busca.setToolTipText("Filtre por serviço, login ou observação (Ctrl+F)");

        adicionar.setToolTipText("Adicionar senha (Ctrl+N)");
        editar.setToolTipText("Editar a senha selecionada (F2)");
        excluir.setToolTipText("Excluir a senha selecionada (Delete)");
        mostrar.setToolTipText("Mostrar a senha selecionada (Enter)");
        verificarVazamento.setToolTipText(
                "Verificar se a senha selecionada aparece em vazamentos públicos");

        JPanel acoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        acoes.setOpaque(false);
        acoes.add(adicionar);
        acoes.add(editar);
        acoes.add(mostrar);
        acoes.add(verificarVazamento);
        acoes.add(excluir);

        JPanel barra = new JPanel(new BorderLayout(16, 0));
        barra.setOpaque(false);
        barra.add(busca, BorderLayout.CENTER);
        barra.add(acoes, BorderLayout.EAST);
        return barra;
    }

    private JPanel criarAreaConteudo() {
        areaConteudo.setOpaque(false);

        JScrollPane rolagem = new JScrollPane(tabela);
        rolagem.setBorder(new LineBorder(EstiloSwing.BORDA, 1, true));
        rolagem.getViewport().setBackground(EstiloSwing.SUPERFICIE);
        rolagem.setBackground(EstiloSwing.SUPERFICIE);

        areaConteudo.add(rolagem, "tabela");
        areaConteudo.add(criarPainelVazio(), "vazio");
        return areaConteudo;
    }

    private JPanel criarPainelVazio() {
        JPanel vazio = new JPanel(new GridBagLayout());
        vazio.setBackground(EstiloSwing.SUPERFICIE);
        vazio.setBorder(new LineBorder(EstiloSwing.BORDA, 1, true));

        JPanel centro = new JPanel();
        centro.setOpaque(false);
        centro.setLayout(new BoxLayout(centro, BoxLayout.Y_AXIS));

        JLabel icone = new JLabel(EstiloSwing.iconeEscudo(66, new Color(0xD1D5DB)));
        icone.setAlignmentX(Component.CENTER_ALIGNMENT);

        vazioTitulo.setAlignmentX(Component.CENTER_ALIGNMENT);

        vazioTexto.setFont(EstiloSwing.fonte(13, Font.PLAIN));
        vazioTexto.setForeground(EstiloSwing.TEXTO_SUAVE);
        vazioTexto.setAlignmentX(Component.CENTER_ALIGNMENT);

        vazioBotao.setAlignmentX(Component.CENTER_ALIGNMENT);
        vazioBotao.addActionListener(e -> {
            if (modoLimparBusca) {
                busca.setText("");
            } else {
                adicionar();
            }
        });

        centro.add(icone);
        centro.add(Box.createVerticalStrut(14));
        centro.add(vazioTitulo);
        centro.add(Box.createVerticalStrut(6));
        centro.add(vazioTexto);
        centro.add(Box.createVerticalStrut(18));
        centro.add(vazioBotao);

        vazio.add(centro, new GridBagConstraints());
        return vazio;
    }

    private JPanel criarRodape() {
        status.setFont(EstiloSwing.fonte(12, Font.PLAIN));
        status.setForeground(EstiloSwing.TEXTO_SUAVE);

        contador.setFont(EstiloSwing.fonte(12, Font.BOLD));
        contador.setForeground(EstiloSwing.TEXTO_SUAVE);

        JPanel rodape = new JPanel(new BorderLayout());
        rodape.setOpaque(false);
        rodape.setBorder(new EmptyBorder(0, 28, 14, 28));
        rodape.add(status, BorderLayout.WEST);
        rodape.add(contador, BorderLayout.EAST);
        return rodape;
    }

    private void configurarTabela() {
        EstiloSwing.configurarTabela(tabela);
        tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabela.setAutoCreateRowSorter(false);
        tabela.setRowSorter(ordenador);
        tabela.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);

        tabela.getColumnModel().getColumn(0).setPreferredWidth(60);
        tabela.getColumnModel().getColumn(0).setMaxWidth(70);
        tabela.getColumnModel().getColumn(1).setPreferredWidth(180);
        tabela.getColumnModel().getColumn(2).setPreferredWidth(240);
        tabela.getColumnModel().getColumn(3).setPreferredWidth(300);

        tabela.getColumnModel().getColumn(0).setCellRenderer(
                EstiloSwing.rendererCelula(SwingConstants.CENTER,
                        EstiloSwing.TEXTO_SUAVE));
        tabela.getColumnModel().getColumn(1).setCellRenderer(
                EstiloSwing.rendererCelula(SwingConstants.LEFT, EstiloSwing.TEXTO));
        tabela.getColumnModel().getColumn(2).setCellRenderer(
                EstiloSwing.rendererCelula(SwingConstants.LEFT, EstiloSwing.TEXTO));
        tabela.getColumnModel().getColumn(3).setCellRenderer(
                EstiloSwing.rendererCelula(SwingConstants.LEFT,
                        EstiloSwing.TEXTO_SUAVE));
    }

    private void configurarEventos() {
        adicionar.addActionListener(e -> adicionar());
        editar.addActionListener(e -> editar());
        excluir.addActionListener(e -> excluir());
        mostrar.addActionListener(e -> mostrarSenha());
        verificarVazamento.addActionListener(e -> verificarVazamento());

        tabela.getSelectionModel().addListSelectionListener(e -> atualizarSelecao());

        tabela.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2
                        && SwingUtilities.isLeftMouseButton(e)
                        && tabela.getSelectedRow() >= 0) {
                    mostrarSenha();
                }
            }

            @Override
            public void mousePressed(MouseEvent e) {
                exibirMenuSeNecessario(e);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                exibirMenuSeNecessario(e);
            }
        });

        busca.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                aplicarFiltro();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                aplicarFiltro();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                aplicarFiltro();
            }
        });

        busca.addActionListener(e -> {
            if (tabela.getRowCount() > 0) {
                tabela.requestFocusInWindow();
                if (tabela.getRowCount() == 1) {
                    tabela.setRowSelectionInterval(0, 0);
                }
            }
        });

        busca.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "limpar");
        busca.getActionMap().put("limpar", acao(() -> busca.setText("")));

        configurarAtalhos();
    }

    /**
     * Recarrega a lista de senhas do usuário autenticado.
     */
    public void carregarDados() {
        try {
            modelo.setSenhas(controller.listarSenhas());
            atualizarTudo();
        } catch (SQLException e) {
            EstiloSwing.erro(this, "Erro ao carregar senhas: " + e.getMessage());
        }
    }

    /**
     * Limpa os dados exibidos ao encerrar a sessão.
     */
    public void limpar() {
        modelo.setSenhas(List.of());
        busca.setText("");
        saudacao.setText("Olá");
        avatar.setNome("");
        atualizarTudo();
    }

    public void definirUsuario(String nome) {
        saudacao.setText("Olá, " + nome);
        avatar.setNome(nome);
    }

    public void focarBusca() {
        SwingUtilities.invokeLater(busca::requestFocusInWindow);
    }

    private void adicionar() {
        DialogoSenha dialogo = new DialogoSenha(
                SwingUtilities.getWindowAncestor(this), controller, null);

        if (dialogo.mostrar()) {
            carregarDados();
            selecionarPorServicoLogin(dialogo.getServicoSalvo(), dialogo.getLoginSalvo());
            status.setText("Senha adicionada com sucesso.");
        }
    }

    private void editar() {
        Senha selecionada = selecionadaOuAviso();

        if (selecionada == null) {
            return;
        }

        DialogoSenha dialogo = new DialogoSenha(
                SwingUtilities.getWindowAncestor(this), controller, selecionada);

        if (dialogo.mostrar()) {
            carregarDados();
            selecionarPorId(selecionada.getId());
            status.setText("Senha atualizada com sucesso.");
        }
    }

    private void excluir() {
        Senha selecionada = selecionadaOuAviso();

        if (selecionada == null) {
            return;
        }

        boolean confirmado = EstiloSwing.confirmar(
                this,
                "Excluir a senha \"" + selecionada.getServico() + "\"?\n"
                + "Esta ação não pode ser desfeita.",
                "Excluir senha"
        );

        if (!confirmado) {
            return;
        }

        try {
            if (controller.excluirSenha(selecionada.getId())) {
                carregarDados();
                status.setText("Senha excluída com sucesso.");
            } else {
                EstiloSwing.erro(this, "Não foi possível excluir a senha.");
            }
        } catch (SQLException e) {
            EstiloSwing.erro(this, "Erro ao excluir senha: " + e.getMessage());
        }
    }

    private void mostrarSenha() {
        Senha selecionada = selecionadaOuAviso();

        if (selecionada == null) {
            return;
        }

        try {
            String senha = controller.revelarSenha(selecionada.getId());
            new DialogoMostrarSenha(
                    SwingUtilities.getWindowAncestor(this), selecionada, senha)
                    .setVisible(true);
        } catch (IllegalArgumentException e) {
            EstiloSwing.info(this, e.getMessage());
        } catch (SQLException | GeneralSecurityException e) {
            EstiloSwing.erro(this, "Erro ao revelar senha: " + e.getMessage());
        }
    }

    private void verificarVazamento() {
        Senha selecionada = selecionadaOuAviso();

        if (selecionada == null) {
            return;
        }

        boolean confirmado = EstiloSwing.confirmar(
                this,
                "Deseja verificar se a senha de \""
                + selecionada.getServico() + "\" já foi vazada?\n\n"
                + "A consulta usa k-anonymity: somente os 5 primeiros "
                + "caracteres do hash SHA-1 são enviados à API Pwned "
                + "Passwords. A senha não sai do seu computador.",
                "Verificar vazamento"
        );

        if (!confirmado) {
            return;
        }

        String senha;

        try {
            senha = controller.revelarSenha(selecionada.getId());
        } catch (IllegalArgumentException e) {
            EstiloSwing.info(this, e.getMessage());
            return;
        } catch (SQLException | GeneralSecurityException e) {
            EstiloSwing.erro(this, "Erro ao ler a senha: " + e.getMessage());
            return;
        }

        int id = selecionada.getId();
        String servico = selecionada.getServico();

        consultandoVazamento = true;
        atualizarSelecao();
        status.setText("Consultando o Pwned Passwords...");

        new SwingWorker<Long, Void>() {
            @Override
            protected Long doInBackground() throws Exception {
                return verificador.verificar(senha);
            }

            @Override
            protected void done() {
                consultandoVazamento = false;
                atualizarSelecao();

                try {
                    long vazamentos = get();

                    if (vazamentos > 0) {
                        status.setText("Senha encontrada em vazamentos públicos.");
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

                    status.setText("Nenhum vazamento encontrado.");
                    DialogoVazamento.mostrarSemVazamentos(
                            SwingUtilities.getWindowAncestor(PainelSenhas.this),
                            servico
                    );
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    status.setText("Consulta de vazamento interrompida.");
                } catch (CancellationException e) {
                    status.setText("Consulta de vazamento cancelada.");
                } catch (ExecutionException e) {
                    Throwable causa = e.getCause();
                    String detalhe = causa == null || causa.getMessage() == null
                            ? "Tente novamente."
                            : causa.getMessage();

                    status.setText("Não foi possível verificar o vazamento.");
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
            status.setText("Senha substituída por uma senha aleatória de "
                    + nova.length() + " caracteres.");

            Senha atualizada = controller.buscarSenha(id);

            if (atualizada != null) {
                new DialogoMostrarSenha(
                        SwingUtilities.getWindowAncestor(this),
                        atualizada,
                        nova,
                        "Senha substituída automaticamente. Atualize-a no serviço."
                ).setVisible(true);
            }
        } catch (IllegalArgumentException e) {
            EstiloSwing.info(this, e.getMessage());
        } catch (SQLException | GeneralSecurityException e) {
            EstiloSwing.erro(this,
                    "Não foi possível substituir a senha: " + e.getMessage());
        }
    }

    private Senha getSelecionada() {
        int linha = tabela.getSelectedRow();

        if (linha < 0) {
            return null;
        }

        return modelo.getSenha(tabela.convertRowIndexToModel(linha));
    }

    private Senha selecionadaOuAviso() {
        Senha senha = getSelecionada();

        if (senha == null) {
            EstiloSwing.info(this, "Selecione uma senha na tabela.");
        }

        return senha;
    }

    private void selecionarPorId(int id) {
        for (int linha = 0; linha < tabela.getRowCount(); linha++) {
            Senha senha = modelo.getSenha(
                    tabela.convertRowIndexToModel(linha));

            if (senha.getId() == id) {
                tabela.setRowSelectionInterval(linha, linha);
                tabela.scrollRectToVisible(tabela.getCellRect(linha, 0, true));
                return;
            }
        }
    }

    private void selecionarPorServicoLogin(String servico, String login) {
        if (servico == null) {
            return;
        }

        for (int linha = 0; linha < tabela.getRowCount(); linha++) {
            Senha senha = modelo.getSenha(
                    tabela.convertRowIndexToModel(linha));

            if (senha.getServico().equalsIgnoreCase(servico)
                    && (login == null || senha.getLogin().equalsIgnoreCase(login))) {
                tabela.setRowSelectionInterval(linha, linha);
                tabela.scrollRectToVisible(tabela.getCellRect(linha, 0, true));
                return;
            }
        }
    }

    private void atualizarTudo() {
        atualizarContador();
        atualizarSelecao();
        atualizarEstadoVazio();
        revalidate();
        repaint();
    }

    private void atualizarSelecao() {
        Senha selecionada = getSelecionada();
        boolean temSelecao = selecionada != null;

        editar.setEnabled(temSelecao);
        excluir.setEnabled(temSelecao);
        mostrar.setEnabled(temSelecao);
        verificarVazamento.setEnabled(temSelecao && !consultandoVazamento);

        if (temSelecao) {
            status.setText("Selecionada: " + selecionada.getServico()
                    + " — " + selecionada.getLogin());
        } else if (modelo.getRowCount() == 0) {
            status.setText("Nenhuma senha cadastrada.");
        } else {
            status.setText("Selecione uma senha para editar, excluir, mostrar ou verificar vazamento.");
        }
    }

    private void atualizarContador() {
        int total = modelo.getRowCount();
        int visiveis = tabela.getRowCount();

        if (total == 0) {
            contador.setText("Nenhuma senha");
        } else if (visiveis == total) {
            contador.setText(total + (total == 1 ? " senha" : " senhas"));
        } else {
            contador.setText(visiveis + " de " + total
                    + (total == 1 ? " senha" : " senhas"));
        }
    }

    private void atualizarEstadoVazio() {
        if (tabela.getRowCount() > 0) {
            modoLimparBusca = false;
            cartoesConteudo.show(areaConteudo, "tabela");
            return;
        }

        cartoesConteudo.show(areaConteudo, "vazio");

        if (modelo.getRowCount() == 0) {
            modoLimparBusca = false;
            vazioTitulo.setText("Nenhuma senha ainda");
            vazioTexto.setText("Adicione sua primeira senha para começar.");
            vazioBotao.setText("Adicionar senha");
        } else {
            modoLimparBusca = true;
            vazioTitulo.setText("Nenhum resultado");
            vazioTexto.setText("Tente outro termo de busca.");
            vazioBotao.setText("Limpar busca");
        }
    }

    private void aplicarFiltro() {
        String termo = busca.getText().trim();

        if (termo.isEmpty()) {
            ordenador.setRowFilter(null);
        } else {
            ordenador.setRowFilter(RowFilter.regexFilter("(?i)" + Pattern.quote(termo)));
        }

        atualizarContador();
        atualizarEstadoVazio();
    }

    private void exibirMenuSeNecessario(MouseEvent evento) {
        if (!evento.isPopupTrigger()) {
            return;
        }

        int linha = tabela.rowAtPoint(evento.getPoint());

        if (linha < 0) {
            return;
        }

        tabela.setRowSelectionInterval(linha, linha);

        JPopupMenu menu = new JPopupMenu();
        JMenuItem itemMostrar = new JMenuItem("Mostrar senha");
        itemMostrar.addActionListener(e -> mostrarSenha());
        JMenuItem itemVerificar = new JMenuItem("Verificar vazamento");
        itemVerificar.addActionListener(e -> verificarVazamento());
        JMenuItem itemEditar = new JMenuItem("Editar");
        itemEditar.addActionListener(e -> editar());
        JMenuItem itemExcluir = new JMenuItem("Excluir");
        itemExcluir.addActionListener(e -> excluir());

        menu.add(itemMostrar);
        menu.add(itemVerificar);
        menu.add(itemEditar);
        menu.addSeparator();
        menu.add(itemExcluir);

        menu.show(tabela, evento.getX(), evento.getY());
    }

    private void configurarAtalhos() {
        tabela.getInputMap(JComponent.WHEN_FOCUSED)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "mostrarSenha");
        tabela.getActionMap().put("mostrarSenha", acao(this::mostrarSenha));

        tabela.getInputMap(JComponent.WHEN_FOCUSED)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_F2, 0), "editar");
        tabela.getActionMap().put("editar", acao(this::editar));

        tabela.getInputMap(JComponent.WHEN_FOCUSED)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0), "excluir");
        tabela.getActionMap().put("excluir", acao(this::excluir));

        getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_N, InputEvent.CTRL_DOWN_MASK),
                        "adicionar");
        getActionMap().put("adicionar", acao(this::adicionar));

        getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_F, InputEvent.CTRL_DOWN_MASK),
                        "focarBusca");
        getActionMap().put("focarBusca", acao(this::focarBusca));
    }

    private static AbstractAction acao(Runnable runnable) {
        return new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent evento) {
                runnable.run();
            }
        };
    }

    private static final class Avatar extends JLabel {

        private String nome = "";

        private Avatar() {
            setPreferredSize(new Dimension(38, 38));
            setMinimumSize(new Dimension(38, 38));
            setMaximumSize(new Dimension(38, 38));
            setOpaque(false);
        }

        private void setNome(String nome) {
            this.nome = nome == null ? "" : nome;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(EstiloSwing.DESTAQUE);
            g2.fillOval(1, 1, getWidth() - 2, getHeight() - 2);

            String inicial = nome.isBlank()
                    ? "?"
                    : nome.substring(0, 1).toUpperCase(Locale.ROOT);
            g2.setColor(Color.WHITE);
            g2.setFont(EstiloSwing.fonte(15, Font.BOLD));
            FontMetrics medidas = g2.getFontMetrics();
            int x = (getWidth() - medidas.stringWidth(inicial)) / 2;
            int y = (getHeight() - medidas.getHeight()) / 2 + medidas.getAscent();
            g2.drawString(inicial, x, y);
            g2.dispose();
        }
    }

    private static final class ModeloTabela extends AbstractTableModel {

        private static final String[] COLUNAS = {"ID", "Serviço", "Login", "Observações"};

        private final List<Senha> dados = new ArrayList<>();

        private void setSenhas(List<Senha> senhas) {
            dados.clear();
            if (senhas != null) {
                dados.addAll(senhas);
            }
            fireTableDataChanged();
        }

        private Senha getSenha(int linha) {
            return dados.get(linha);
        }

        @Override
        public int getRowCount() {
            return dados.size();
        }

        @Override
        public int getColumnCount() {
            return COLUNAS.length;
        }

        @Override
        public String getColumnName(int coluna) {
            return COLUNAS[coluna];
        }

        @Override
        public Class<?> getColumnClass(int coluna) {
            return coluna == 0 ? Integer.class : String.class;
        }

        @Override
        public Object getValueAt(int linha, int coluna) {
            Senha senha = dados.get(linha);
            return switch (coluna) {
                case 0 -> senha.getId();
                case 1 -> senha.getServico();
                case 2 -> senha.getLogin();
                case 3 -> senha.getObservacoes();
                default -> "";
            };
        }

        @Override
        public boolean isCellEditable(int linha, int coluna) {
            return false;
        }
    }
}

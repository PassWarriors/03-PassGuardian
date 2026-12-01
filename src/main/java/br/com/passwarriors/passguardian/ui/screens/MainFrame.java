package br.com.passwarriors.passguardian.ui.screens;

import br.com.passwarriors.passguardian.controller.AutenticacaoController;
import br.com.passwarriors.passguardian.controller.CategoriaController;
import br.com.passwarriors.passguardian.controller.CofreController;
import br.com.passwarriors.passguardian.controller.CredencialController;
import br.com.passwarriors.passguardian.integration.hibp.ResultadoHibp;
import br.com.passwarriors.passguardian.model.Categoria;
import br.com.passwarriors.passguardian.model.Cofre;
import br.com.passwarriors.passguardian.model.Credencial;
import br.com.passwarriors.passguardian.service.SessaoUsuario;
import br.com.passwarriors.passguardian.ui.components.CredencialTableModel;
import br.com.passwarriors.passguardian.ui.components.UiUtils;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;

/**
 * Tela principal após autenticação. Não contém SQL nem criptografia; delega
 * todas as operações aos controllers.
 */
public final class MainFrame extends JFrame {

    private final AutenticacaoController autenticacaoController;
    private final CofreController cofreController;
    private final CategoriaController categoriaController;
    private final CredencialController credencialController;
    private final SessaoUsuario sessao;

    private final DefaultListModel<Cofre> modeloCofres = new DefaultListModel<>();
    private final DefaultListModel<Categoria> modeloCategorias = new DefaultListModel<>();
    private final CredencialTableModel modeloCredenciais = new CredencialTableModel();

    private final JList<Cofre> listaCofres = new JList<>(modeloCofres);
    private final JList<Categoria> listaCategorias = new JList<>(modeloCategorias);
    private final JTable tabelaCredenciais = new JTable(modeloCredenciais);

    private final JButton botaoRenomearCofre = new JButton("Renomear");
    private final JButton botaoExcluirCofre = new JButton("Excluir");
    private final JButton botaoNovaCredencial = new JButton("Nova");
    private final JButton botaoEditarCredencial = new JButton("Editar");
    private final JButton botaoExcluirCredencial = new JButton("Excluir");
    private final JButton botaoRevelar = new JButton("Revelar senha");
    private final JButton botaoHibp = new JButton("Verificar vazamento");
    private final JButton botaoRenomearCategoria = new JButton("Renomear");
    private final JButton botaoExcluirCategoria = new JButton("Excluir");

    private final JLabel status = new JLabel(" ");

    public MainFrame(AutenticacaoController autenticacaoController,
                     CofreController cofreController,
                     CategoriaController categoriaController,
                     CredencialController credencialController,
                     SessaoUsuario sessao) {
        super("PASSGUARDIAN — Gerenciador de Senhas");
        this.autenticacaoController = autenticacaoController;
        this.cofreController = cofreController;
        this.categoriaController = categoriaController;
        this.credencialController = credencialController;
        this.sessao = sessao;

        montarInterface();
        carregarCategorias();
        carregarCofres();
        atualizarBotoes();
    }

    private void montarInterface() {
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setJMenuBar(montarMenu());

        JLabel usuario = new JLabel("Usuário: " + sessao.getUsuario().getNome()
                + "  <" + sessao.getUsuario().getEmail() + ">");
        usuario.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        JTabbedPane abas = new JTabbedPane();
        abas.addTab("Cofres e credenciais", montarAbaCofres());
        abas.addTab("Categorias", montarAbaCategorias());

        status.setBorder(BorderFactory.createEmptyBorder(4, 10, 6, 10));

        setLayout(new BorderLayout());
        add(usuario, BorderLayout.NORTH);
        add(abas, BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);

        setPreferredSize(new Dimension(1000, 650));
        pack();
        setLocationRelativeTo(null);
    }

    private JMenuBar montarMenu() {
        JMenu menuConta = new JMenu("Conta");
        JMenuItem itemAlterarSenha = new JMenuItem("Alterar senha mestra...");
        itemAlterarSenha.addActionListener(evento -> AlterarSenhaDialog.mostrar(
                this, autenticacaoController, sessao));
        JMenuItem itemSair = new JMenuItem("Sair");
        itemSair.addActionListener(evento -> sair());
        menuConta.add(itemAlterarSenha);
        menuConta.addSeparator();
        menuConta.add(itemSair);

        JMenu menuAjuda = new JMenu("Ajuda");
        JMenuItem itemSobre = new JMenuItem("Sobre o PASSGUARDIAN");
        itemSobre.addActionListener(evento -> UiUtils.info(this,
                "PASSGUARDIAN 0.1.0\n"
                + "Gerenciador de senhas desktop com Java 17, JDBC e MySQL 8.\n"
                + "Argon2id para autenticação e AES-GCM para as credenciais."));
        menuAjuda.add(itemSobre);

        JMenuBar barra = new JMenuBar();
        barra.add(menuConta);
        barra.add(menuAjuda);
        return barra;
    }

    private JPanel montarAbaCofres() {
        listaCofres.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        listaCofres.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> lista, Object valor,
                                                          int indice, boolean selecionado,
                                                          boolean foco) {
                super.getListCellRendererComponent(lista, valor, indice, selecionado, foco);
                setText(valor instanceof Cofre cofre ? cofre.getNome() : "");
                return this;
            }
        });
        listaCofres.addListSelectionListener(evento -> {
            if (!evento.getValueIsAdjusting()) {
                carregarCredenciais();
                atualizarBotoes();
            }
        });

        JButton botaoNovoCofre = new JButton("Novo cofre");
        botaoNovoCofre.addActionListener(evento -> novoCofre());
        botaoRenomearCofre.addActionListener(evento -> renomearCofre());
        botaoExcluirCofre.addActionListener(evento -> excluirCofre());

        JPanel botoesCofre = new JPanel(new GridLayout(0, 1, 4, 4));
        botoesCofre.add(botaoNovoCofre);
        botoesCofre.add(botaoRenomearCofre);
        botoesCofre.add(botaoExcluirCofre);

        JPanel painelCofres = new JPanel(new BorderLayout(4, 4));
        painelCofres.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 4));
        painelCofres.add(new JLabel("Cofres"), BorderLayout.NORTH);
        painelCofres.add(new JScrollPane(listaCofres), BorderLayout.CENTER);
        painelCofres.add(botoesCofre, BorderLayout.SOUTH);

        tabelaCredenciais.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabelaCredenciais.setRowHeight(24);
        tabelaCredenciais.getSelectionModel().addListSelectionListener(
                evento -> atualizarBotoes());
        tabelaCredenciais.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent evento) {
                if (evento.getClickCount() == 2) {
                    editarCredencial();
                }
            }
        });

        botaoNovaCredencial.addActionListener(evento -> novaCredencial());
        botaoEditarCredencial.addActionListener(evento -> editarCredencial());
        botaoExcluirCredencial.addActionListener(evento -> excluirCredencial());
        botaoRevelar.addActionListener(evento -> revelarSenha());
        botaoHibp.addActionListener(evento -> verificarVazamento());

        JPanel botoesCredencial = new JPanel(new GridLayout(1, 0, 4, 4));
        botoesCredencial.add(botaoNovaCredencial);
        botoesCredencial.add(botaoEditarCredencial);
        botoesCredencial.add(botaoExcluirCredencial);
        botoesCredencial.add(botaoRevelar);
        botoesCredencial.add(botaoHibp);

        JPanel painelCredenciais = new JPanel(new BorderLayout(4, 4));
        painelCredenciais.setBorder(BorderFactory.createEmptyBorder(8, 4, 8, 8));
        painelCredenciais.add(new JLabel("Credenciais do cofre"), BorderLayout.NORTH);
        painelCredenciais.add(new JScrollPane(tabelaCredenciais), BorderLayout.CENTER);
        painelCredenciais.add(botoesCredencial, BorderLayout.SOUTH);

        JSplitPane divisao = new JSplitPane(
                JSplitPane.HORIZONTAL_SPLIT, painelCofres, painelCredenciais);
        divisao.setDividerLocation(240);
        divisao.setResizeWeight(0.25);

        JPanel painel = new JPanel(new BorderLayout());
        painel.add(divisao, BorderLayout.CENTER);
        return painel;
    }

    private JPanel montarAbaCategorias() {
        listaCategorias.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        listaCategorias.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> lista, Object valor,
                                                          int indice, boolean selecionado,
                                                          boolean foco) {
                super.getListCellRendererComponent(lista, valor, indice, selecionado, foco);
                setText(valor instanceof Categoria categoria ? categoria.getNome() : "");
                return this;
            }
        });
        listaCategorias.addListSelectionListener(evento -> atualizarBotoes());

        JButton botaoNovaCategoria = new JButton("Nova categoria");
        botaoNovaCategoria.addActionListener(evento -> novaCategoria());
        botaoRenomearCategoria.addActionListener(evento -> renomearCategoria());
        botaoExcluirCategoria.addActionListener(evento -> excluirCategoria());

        JPanel botoes = new JPanel(new GridLayout(1, 0, 4, 4));
        botoes.add(botaoNovaCategoria);
        botoes.add(botaoRenomearCategoria);
        botoes.add(botaoExcluirCategoria);

        JPanel painel = new JPanel(new BorderLayout(4, 4));
        painel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        painel.add(new JLabel("Categorias do usuário"), BorderLayout.NORTH);
        painel.add(new JScrollPane(listaCategorias), BorderLayout.CENTER);
        painel.add(botoes, BorderLayout.SOUTH);
        return painel;
    }

    private void carregarCofres() {
        try {
            List<Cofre> cofres = cofreController.listar(sessao);
            Long selecionado = cofreSelecionado() == null ? null : cofreSelecionado().getId();

            modeloCofres.clear();
            for (Cofre cofre : cofres) {
                modeloCofres.addElement(cofre);
            }

            if (selecionado != null) {
                selecionarCofrePorId(selecionado);
            }
            if (listaCofres.getSelectedIndex() < 0 && !modeloCofres.isEmpty()) {
                listaCofres.setSelectedIndex(0);
            }
            if (modeloCofres.isEmpty()) {
                modeloCredenciais.setCredenciais(List.of());
            }
            atualizarBotoes();
        } catch (RuntimeException excecao) {
            UiUtils.erro(this, excecao);
        }
    }

    private void carregarCategorias() {
        try {
            List<Categoria> categorias = categoriaController.listar(sessao);
            modeloCategorias.clear();
            for (Categoria categoria : categorias) {
                modeloCategorias.addElement(categoria);
            }
            atualizarBotoes();
        } catch (RuntimeException excecao) {
            UiUtils.erro(this, excecao);
        }
    }

    private void carregarCredenciais() {
        Cofre cofre = cofreSelecionado();
        if (cofre == null) {
            modeloCredenciais.setCredenciais(List.of());
            return;
        }

        try {
            modeloCredenciais.setCredenciais(
                    credencialController.listarPorCofre(sessao, cofre.getId()));
            status.setText("Cofre \"" + cofre.getNome() + "\": "
                    + modeloCredenciais.getRowCount() + " credencial(is).");
        } catch (RuntimeException excecao) {
            UiUtils.erro(this, excecao);
        }
    }

    private void novoCofre() {
        String nome = JOptionPane.showInputDialog(
                this, "Nome do cofre:", "Novo cofre", JOptionPane.QUESTION_MESSAGE);
        if (nome == null || nome.isBlank()) {
            return;
        }
        try {
            Cofre cofre = cofreController.criar(sessao, nome);
            carregarCofres();
            selecionarCofrePorId(cofre.getId());
        } catch (RuntimeException excecao) {
            UiUtils.erro(this, excecao);
        }
    }

    private void renomearCofre() {
        Cofre cofre = cofreSelecionado();
        if (cofre == null) {
            return;
        }
        String nome = JOptionPane.showInputDialog(
                this, "Novo nome do cofre:", cofre.getNome());
        if (nome == null || nome.isBlank()) {
            return;
        }
        try {
            cofreController.renomear(sessao, cofre.getId(), nome);
            carregarCofres();
        } catch (RuntimeException excecao) {
            UiUtils.erro(this, excecao);
        }
    }

    private void excluirCofre() {
        Cofre cofre = cofreSelecionado();
        if (cofre == null) {
            return;
        }
        if (!UiUtils.confirmar(this, "Excluir o cofre \"" + cofre.getNome()
                + "\"? Credenciais existentes impedem a exclusão.")) {
            return;
        }
        try {
            cofreController.excluir(sessao, cofre.getId());
            carregarCofres();
        } catch (RuntimeException excecao) {
            UiUtils.erro(this, excecao);
        }
    }

    private void novaCategoria() {
        String nome = JOptionPane.showInputDialog(
                this, "Nome da categoria:", "Nova categoria", JOptionPane.QUESTION_MESSAGE);
        if (nome == null || nome.isBlank()) {
            return;
        }
        try {
            Categoria categoria = categoriaController.criar(sessao, nome);
            carregarCategorias();
            selecionarCategoriaPorId(categoria.getId());
        } catch (RuntimeException excecao) {
            UiUtils.erro(this, excecao);
        }
    }

    private void renomearCategoria() {
        Categoria categoria = categoriaSelecionada();
        if (categoria == null) {
            return;
        }
        String nome = JOptionPane.showInputDialog(
                this, "Novo nome da categoria:", categoria.getNome());
        if (nome == null || nome.isBlank()) {
            return;
        }
        try {
            categoriaController.renomear(sessao, categoria.getId(), nome);
            carregarCategorias();
            selecionarCategoriaPorId(categoria.getId());
        } catch (RuntimeException excecao) {
            UiUtils.erro(this, excecao);
        }
    }

    private void excluirCategoria() {
        Categoria categoria = categoriaSelecionada();
        if (categoria == null) {
            return;
        }
        if (!UiUtils.confirmar(this, "Excluir a categoria \"" + categoria.getNome()
                + "\"? Credenciais vinculadas impedem a exclusão.")) {
            return;
        }
        try {
            categoriaController.excluir(sessao, categoria.getId());
            carregarCategorias();
        } catch (RuntimeException excecao) {
            UiUtils.erro(this, excecao);
        }
    }

    private void novaCredencial() {
        Cofre cofre = cofreSelecionado();
        if (cofre == null) {
            UiUtils.info(this, "Crie ou selecione um cofre primeiro.");
            return;
        }
        if (CredencialDialog.mostrar(this, sessao, credencialController,
                cofres(), categorias(), null, cofre.getId())) {
            carregarCredenciais();
        }
    }

    private void editarCredencial() {
        Credencial credencial = credencialSelecionada();
        if (credencial == null) {
            return;
        }
        long cofreId = credencial.getCofre() == null
                ? 0
                : credencial.getCofre().getId();
        if (CredencialDialog.mostrar(this, sessao, credencialController,
                cofres(), categorias(), credencial, cofreId)) {
            carregarCredenciais();
        }
    }

    private void excluirCredencial() {
        Credencial credencial = credencialSelecionada();
        if (credencial == null) {
            return;
        }
        if (!UiUtils.confirmar(this,
                "Excluir a credencial \"" + credencial.getTitulo() + "\"?")) {
            return;
        }
        try {
            credencialController.excluir(sessao, credencial.getId());
            carregarCredenciais();
        } catch (RuntimeException excecao) {
            UiUtils.erro(this, excecao);
        }
    }

    private void revelarSenha() {
        Credencial credencial = credencialSelecionada();
        if (credencial == null) {
            return;
        }
        try {
            String senha = credencialController.revelarSenha(sessao, credencial.getId());
            SenhaReveladaDialog.mostrar(this, credencial.getTitulo(), senha);
        } catch (RuntimeException excecao) {
            UiUtils.erro(this, excecao);
        }
    }

    private void verificarVazamento() {
        Credencial credencial = credencialSelecionada();
        if (credencial == null) {
            return;
        }

        botaoHibp.setEnabled(false);
        status.setText("Consultando o Have I Been Pwned...");

        new SwingWorker<ResultadoHibp, Void>() {
            @Override
            protected ResultadoHibp doInBackground() {
                return credencialController.verificarVazamento(sessao, credencial.getId());
            }

            @Override
            protected void done() {
                botaoHibp.setEnabled(true);
                try {
                    ResultadoHibp resultado = get();
                    switch (resultado.status()) {
                        case VAZADA -> JOptionPane.showMessageDialog(
                                MainFrame.this,
                                "Esta senha apareceu em " + resultado.ocorrencias()
                                        + " vazamento(s) conhecido(s).\n"
                                        + "Considere trocá-la.",
                                "PASSGUARDIAN", JOptionPane.WARNING_MESSAGE);
                        case NAO_VAZADA -> JOptionPane.showMessageDialog(
                                MainFrame.this,
                                "Esta senha não foi encontrada nos vazamentos conhecidos.",
                                "PASSGUARDIAN", JOptionPane.INFORMATION_MESSAGE);
                        case INDISPONIVEL -> JOptionPane.showMessageDialog(
                                MainFrame.this,
                                "Não foi possível consultar o serviço agora.\n"
                                        + "Nenhuma conclusão de segurança foi emitida.",
                                "PASSGUARDIAN", JOptionPane.WARNING_MESSAGE);
                    }
                    status.setText("Consulta HIBP concluída.");
                } catch (InterruptedException excecao) {
                    Thread.currentThread().interrupt();
                    status.setText("Consulta interrompida.");
                } catch (ExecutionException excecao) {
                    status.setText(" ");
                    UiUtils.erro(MainFrame.this,
                            excecao.getCause() == null ? excecao : excecao.getCause());
                }
            }
        }.execute();
    }

    private void sair() {
        if (!UiUtils.confirmar(this, "Encerrar a sessão e sair?")) {
            return;
        }
        autenticacaoController.sair(sessao);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        dispose();
        new LoginFrame(autenticacaoController, cofreController,
                categoriaController, credencialController).setVisible(true);
    }

    private void atualizarBotoes() {
        boolean cofreSelecionado = cofreSelecionado() != null;
        boolean credencialSelecionada = credencialSelecionada() != null;
        boolean categoriaSelecionada = categoriaSelecionada() != null;

        botaoRenomearCofre.setEnabled(cofreSelecionado);
        botaoExcluirCofre.setEnabled(cofreSelecionado);
        botaoNovaCredencial.setEnabled(cofreSelecionado);
        botaoEditarCredencial.setEnabled(credencialSelecionada);
        botaoExcluirCredencial.setEnabled(credencialSelecionada);
        botaoRevelar.setEnabled(credencialSelecionada);
        botaoHibp.setEnabled(credencialSelecionada);
        botaoRenomearCategoria.setEnabled(categoriaSelecionada);
        botaoExcluirCategoria.setEnabled(categoriaSelecionada);
    }

    private Cofre cofreSelecionado() {
        return listaCofres.getSelectedValue();
    }

    private Categoria categoriaSelecionada() {
        return listaCategorias.getSelectedValue();
    }

    private Credencial credencialSelecionada() {
        int linha = tabelaCredenciais.getSelectedRow();
        if (linha < 0 || linha >= modeloCredenciais.getRowCount()) {
            return null;
        }
        return modeloCredenciais.getCredencial(linha);
    }

    private void selecionarCofrePorId(Long id) {
        if (id == null) {
            return;
        }
        for (int i = 0; i < modeloCofres.size(); i++) {
            if (id.equals(modeloCofres.get(i).getId())) {
                listaCofres.setSelectedIndex(i);
                return;
            }
        }
    }

    private void selecionarCategoriaPorId(Long id) {
        if (id == null) {
            return;
        }
        for (int i = 0; i < modeloCategorias.size(); i++) {
            if (id.equals(modeloCategorias.get(i).getId())) {
                listaCategorias.setSelectedIndex(i);
                return;
            }
        }
    }

    private List<Cofre> cofres() {
        List<Cofre> lista = new ArrayList<>();
        for (int i = 0; i < modeloCofres.size(); i++) {
            lista.add(modeloCofres.get(i));
        }
        return lista;
    }

    private List<Categoria> categorias() {
        List<Categoria> lista = new ArrayList<>();
        for (int i = 0; i < modeloCategorias.size(); i++) {
            lista.add(modeloCategorias.get(i));
        }
        return lista;
    }
}

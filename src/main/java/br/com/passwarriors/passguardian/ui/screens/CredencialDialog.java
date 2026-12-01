package br.com.passwarriors.passguardian.ui.screens;

import br.com.passwarriors.passguardian.controller.CredencialController;
import br.com.passwarriors.passguardian.model.Categoria;
import br.com.passwarriors.passguardian.model.Cofre;
import br.com.passwarriors.passguardian.model.Credencial;
import br.com.passwarriors.passguardian.service.SessaoUsuario;
import br.com.passwarriors.passguardian.ui.components.UiUtils;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.util.Arrays;
import java.util.List;

/**
 * Formulário de criação e edição de credenciais.
 *
 * <p>Na edição, deixar a senha em branco mantém a senha atual. A cifragem é
 * responsabilidade do serviço.</p>
 */
public final class CredencialDialog extends JDialog {

    private final SessaoUsuario sessao;
    private final CredencialController controller;
    private final Credencial existente;

    private final JTextField campoTitulo = new JTextField(24);
    private final JTextField campoLogin = new JTextField(24);
    private final JPasswordField campoSenha = new JPasswordField(24);
    private final JTextField campoUrl = new JTextField(24);
    private final JTextArea campoObservacoes = new JTextArea(5, 24);
    private final JComboBox<Cofre> comboCofre = new JComboBox<>();
    private final JComboBox<Categoria> comboCategoria = new JComboBox<>();

    private boolean salvo;

    private CredencialDialog(Window pai,
                             SessaoUsuario sessao,
                             CredencialController controller,
                             List<Cofre> cofres,
                             List<Categoria> categorias,
                             Credencial existente,
                             long cofreInicialId) {
        super(pai, existente == null ? "Nova credencial" : "Editar credencial",
                ModalityType.APPLICATION_MODAL);
        this.sessao = sessao;
        this.controller = controller;
        this.existente = existente;
        preencherCombos(cofres, categorias);
        montarInterface();
        preencherCampos(existente, cofreInicialId);
    }

    public static boolean mostrar(Window pai,
                                  SessaoUsuario sessao,
                                  CredencialController controller,
                                  List<Cofre> cofres,
                                  List<Categoria> categorias,
                                  Credencial existente,
                                  long cofreInicialId) {
        CredencialDialog dialogo = new CredencialDialog(
                pai, sessao, controller, cofres, categorias, existente, cofreInicialId);
        dialogo.setVisible(true);
        return dialogo.salvo;
    }

    private void preencherCombos(List<Cofre> cofres, List<Categoria> categorias) {
        comboCofre.setModel(new DefaultComboBoxModel<>(cofres.toArray(Cofre[]::new)));
        comboCofre.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> lista, Object valor,
                                                          int indice, boolean selecionado,
                                                          boolean foco) {
                super.getListCellRendererComponent(lista, valor, indice, selecionado, foco);
                setText(valor instanceof Cofre cofre ? cofre.getNome() : "");
                return this;
            }
        });

        DefaultComboBoxModel<Categoria> modelo = new DefaultComboBoxModel<>();
        modelo.addElement(null);
        for (Categoria categoria : categorias) {
            modelo.addElement(categoria);
        }
        comboCategoria.setModel(modelo);
        comboCategoria.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> lista, Object valor,
                                                          int indice, boolean selecionado,
                                                          boolean foco) {
                super.getListCellRendererComponent(lista, valor, indice, selecionado, foco);
                setText(valor instanceof Categoria categoria
                        ? categoria.getNome()
                        : "Sem categoria");
                return this;
            }
        });
    }

    private void montarInterface() {
        JPanel formulario = new JPanel(new GridBagLayout());
        formulario.setBorder(BorderFactory.createEmptyBorder(16, 16, 8, 16));

        GridBagConstraints restricoes = new GridBagConstraints();
        restricoes.insets = new Insets(4, 4, 4, 4);
        restricoes.anchor = GridBagConstraints.WEST;
        restricoes.fill = GridBagConstraints.HORIZONTAL;
        restricoes.weightx = 1;

        adicionarLinha(formulario, restricoes, 0, "Título:", campoTitulo);
        adicionarLinha(formulario, restricoes, 1, "Login:", campoLogin);

        String rotuloSenha = existente == null ? "Senha:" : "Nova senha:";
        adicionarLinha(formulario, restricoes, 2, rotuloSenha, campoSenha);
        if (existente != null) {
            campoSenha.setToolTipText("Deixe em branco para manter a senha atual.");
        }

        adicionarLinha(formulario, restricoes, 3, "URL:", campoUrl);
        adicionarLinha(formulario, restricoes, 4, "Cofre:", comboCofre);
        adicionarLinha(formulario, restricoes, 5, "Categoria:", comboCategoria);

        campoObservacoes.setLineWrap(true);
        campoObservacoes.setWrapStyleWord(true);
        restricoes.gridx = 0;
        restricoes.gridy = 6;
        restricoes.weightx = 0;
        restricoes.anchor = GridBagConstraints.NORTHWEST;
        formulario.add(new JLabel("Observações:"), restricoes);

        restricoes.gridx = 1;
        restricoes.weightx = 1;
        restricoes.fill = GridBagConstraints.BOTH;
        restricoes.weighty = 1;
        formulario.add(new JScrollPane(campoObservacoes), restricoes);

        JButton botaoCancelar = new JButton("Cancelar");
        botaoCancelar.addActionListener(evento -> dispose());

        JButton botaoSalvar = new JButton("Salvar");
        botaoSalvar.addActionListener(evento -> salvar());
        getRootPane().setDefaultButton(botaoSalvar);

        JPanel botoes = new JPanel();
        botoes.add(botaoCancelar);
        botoes.add(botaoSalvar);

        setLayout(new BorderLayout());
        add(formulario, BorderLayout.CENTER);
        add(botoes, BorderLayout.SOUTH);

        setPreferredSize(new Dimension(560, 520));
        pack();
        setLocationRelativeTo(getOwner());
        setResizable(true);
    }

    private static void adicionarLinha(JPanel painel, GridBagConstraints restricoes,
                                       int linha, String rotulo, Component campo) {
        restricoes.gridx = 0;
        restricoes.gridy = linha;
        restricoes.gridwidth = 1;
        restricoes.weightx = 0;
        restricoes.weighty = 0;
        restricoes.fill = GridBagConstraints.HORIZONTAL;
        restricoes.anchor = GridBagConstraints.WEST;
        painel.add(new JLabel(rotulo), restricoes);

        restricoes.gridx = 1;
        restricoes.weightx = 1;
        painel.add(campo, restricoes);
    }

    private void preencherCampos(Credencial credencial, long cofreInicialId) {
        if (credencial != null) {
            campoTitulo.setText(credencial.getTitulo());
            campoLogin.setText(credencial.getLogin());
            campoUrl.setText(credencial.getUrl() == null ? "" : credencial.getUrl());
            campoObservacoes.setText(
                    credencial.getObservacoes() == null ? "" : credencial.getObservacoes());

            if (credencial.getCofre() != null) {
                selecionarCofre(credencial.getCofre().getId());
            }
            if (credencial.getCategoria() != null) {
                selecionarCategoria(credencial.getCategoria().getId());
            } else {
                comboCategoria.setSelectedItem(null);
            }
        } else {
            selecionarCofre(cofreInicialId);
            comboCategoria.setSelectedItem(null);
        }
    }

    private void selecionarCofre(Long id) {
        if (id == null) {
            return;
        }
        for (int i = 0; i < comboCofre.getItemCount(); i++) {
            Cofre cofre = comboCofre.getItemAt(i);
            if (id.equals(cofre.getId())) {
                comboCofre.setSelectedIndex(i);
                return;
            }
        }
    }

    private void selecionarCategoria(Long id) {
        if (id == null) {
            comboCategoria.setSelectedItem(null);
            return;
        }
        for (int i = 0; i < comboCategoria.getItemCount(); i++) {
            Categoria categoria = comboCategoria.getItemAt(i);
            if (categoria != null && id.equals(categoria.getId())) {
                comboCategoria.setSelectedIndex(i);
                return;
            }
        }
    }

    private void salvar() {
        String titulo = campoTitulo.getText().trim();
        String login = campoLogin.getText().trim();
        String url = campoUrl.getText().trim();
        String observacoes = campoObservacoes.getText().trim();
        Cofre cofre = (Cofre) comboCofre.getSelectedItem();
        Categoria categoria = (Categoria) comboCategoria.getSelectedItem();

        if (titulo.isEmpty() || login.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Informe título e login.", "PASSGUARDIAN",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (cofre == null || cofre.getId() == null) {
            JOptionPane.showMessageDialog(this,
                    "Selecione um cofre.", "PASSGUARDIAN",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        char[] caracteres = campoSenha.getPassword();
        String senha = new String(caracteres);
        Arrays.fill(caracteres, '\0');

        if (existente == null && senha.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Informe a senha da credencial.", "PASSGUARDIAN",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        Long categoriaId = categoria == null ? null : categoria.getId();

        try {
            if (existente == null) {
                controller.criar(sessao, cofre.getId(), categoriaId,
                        titulo, login, senha,
                        url.isEmpty() ? null : url,
                        observacoes.isEmpty() ? null : observacoes);
            } else {
                controller.atualizar(sessao, existente.getId(), cofre.getId(), categoriaId,
                        titulo, login, senha.isEmpty() ? null : senha,
                        url.isEmpty() ? null : url,
                        observacoes.isEmpty() ? null : observacoes);
            }
            salvo = true;
            dispose();
        } catch (RuntimeException excecao) {
            UiUtils.erro(this, excecao);
        }
    }
}

package br.com.passwarriors.passguardian.ui.screens;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.util.Arrays;

/**
 * Diálogo de coleta de dados para cadastro. Não chama serviços; devolve os
 * dados para a tela de login orquestrar a operação.
 */
public final class CadastroDialog extends JDialog {

    private final JTextField campoNome = new JTextField(24);
    private final JTextField campoEmail = new JTextField(24);
    private final JPasswordField campoSenha = new JPasswordField(24);
    private final JPasswordField campoConfirmacao = new JPasswordField(24);

    private DadosCadastro dados;

    private CadastroDialog(Window pai) {
        super(pai, "Criar conta", ModalityType.APPLICATION_MODAL);
        montarInterface();
    }

    public static DadosCadastro mostrar(Window pai) {
        CadastroDialog dialogo = new CadastroDialog(pai);
        dialogo.setVisible(true);
        return dialogo.dados;
    }

    private void montarInterface() {
        JPanel formulario = new JPanel(new GridBagLayout());
        formulario.setBorder(BorderFactory.createEmptyBorder(16, 16, 8, 16));

        GridBagConstraints restricoes = new GridBagConstraints();
        restricoes.insets = new Insets(4, 4, 4, 4);
        restricoes.anchor = GridBagConstraints.WEST;
        restricoes.fill = GridBagConstraints.HORIZONTAL;
        restricoes.weightx = 1;

        adicionarLinha(formulario, restricoes, 0, "Nome:", campoNome);
        adicionarLinha(formulario, restricoes, 1, "E-mail:", campoEmail);
        adicionarLinha(formulario, restricoes, 2, "Senha mestra:", campoSenha);
        adicionarLinha(formulario, restricoes, 3, "Confirmar senha:", campoConfirmacao);

        JLabel dica = new JLabel("A senha mestra protege todos os cofres. Use pelo menos 8 caracteres.");
        dica.setEnabled(false);
        restricoes.gridx = 0;
        restricoes.gridy = 4;
        restricoes.gridwidth = 2;
        formulario.add(dica, restricoes);

        JButton botaoCancelar = new JButton("Cancelar");
        botaoCancelar.addActionListener(evento -> cancelar());

        JButton botaoCriar = new JButton("Criar conta");
        botaoCriar.addActionListener(evento -> confirmar());
        getRootPane().setDefaultButton(botaoCriar);

        JPanel botoes = new JPanel();
        botoes.add(botaoCancelar);
        botoes.add(botaoCriar);

        getRootPane().registerKeyboardAction(
                (ActionEvent evento) -> cancelar(),
                KeyStroke.getKeyStroke("ESCAPE"),
                javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW);

        setLayout(new BorderLayout());
        add(formulario, BorderLayout.CENTER);
        add(botoes, BorderLayout.SOUTH);

        setPreferredSize(new Dimension(460, 300));
        pack();
        setLocationRelativeTo(getOwner());
        setResizable(false);
    }

    private static void adicionarLinha(JPanel painel, GridBagConstraints restricoes,
                                       int linha, String rotulo, java.awt.Component campo) {
        restricoes.gridx = 0;
        restricoes.gridy = linha;
        restricoes.gridwidth = 1;
        restricoes.weightx = 0;
        painel.add(new JLabel(rotulo), restricoes);

        restricoes.gridx = 1;
        restricoes.weightx = 1;
        painel.add(campo, restricoes);
    }

    private void confirmar() {
        String nome = campoNome.getText().trim();
        String email = campoEmail.getText().trim();
        char[] senha = campoSenha.getPassword();
        char[] confirmacao = campoConfirmacao.getPassword();

        try {
            if (nome.isEmpty() || email.isEmpty()) {
                JOptionPane.showMessageDialog(this,
                        "Informe nome e e-mail.", "PASSGUARDIAN",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (senha.length == 0) {
                JOptionPane.showMessageDialog(this,
                        "Informe a senha mestra.", "PASSGUARDIAN",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (!Arrays.equals(senha, confirmacao)) {
                JOptionPane.showMessageDialog(this,
                        "As senhas não conferem.", "PASSGUARDIAN",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }

            dados = new DadosCadastro(nome, email, new String(senha));
            dispose();
        } finally {
            Arrays.fill(senha, '\0');
            Arrays.fill(confirmacao, '\0');
        }
    }

    private void cancelar() {
        dados = null;
        dispose();
    }

    /**
     * Dados coletados. A senha existe apenas em memória até o cadastro.
     */
    public record DadosCadastro(String nome, String email, String senha) {
    }
}

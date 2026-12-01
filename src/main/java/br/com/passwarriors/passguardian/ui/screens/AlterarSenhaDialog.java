package br.com.passwarriors.passguardian.ui.screens;

import br.com.passwarriors.passguardian.controller.AutenticacaoController;
import br.com.passwarriors.passguardian.service.SessaoUsuario;
import br.com.passwarriors.passguardian.ui.components.UiUtils;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.util.Arrays;
import java.util.concurrent.ExecutionException;

/**
 * Diálogo de troca da senha mestra. A operação reencapsula a DEK no serviço e
 * roda fora da EDT, pois o Argon2id é intencionalmente custoso.
 */
public final class AlterarSenhaDialog extends JDialog {

    private final AutenticacaoController controller;
    private final SessaoUsuario sessao;

    private final JPasswordField campoAtual = new JPasswordField(22);
    private final JPasswordField campoNova = new JPasswordField(22);
    private final JPasswordField campoConfirmacao = new JPasswordField(22);
    private final JButton botaoCancelar = new JButton("Cancelar");
    private final JButton botaoSalvar = new JButton("Alterar");
    private final JLabel status = new JLabel(" ");

    private AlterarSenhaDialog(Window pai, AutenticacaoController controller,
                               SessaoUsuario sessao) {
        super(pai, "Alterar senha mestra", ModalityType.APPLICATION_MODAL);
        this.controller = controller;
        this.sessao = sessao;
        montarInterface();
    }

    public static void mostrar(Window pai, AutenticacaoController controller,
                               SessaoUsuario sessao) {
        new AlterarSenhaDialog(pai, controller, sessao).setVisible(true);
    }

    private void montarInterface() {
        JPanel formulario = new JPanel(new GridBagLayout());
        formulario.setBorder(BorderFactory.createEmptyBorder(16, 16, 8, 16));

        GridBagConstraints restricoes = new GridBagConstraints();
        restricoes.insets = new Insets(4, 4, 4, 4);
        restricoes.anchor = GridBagConstraints.WEST;
        restricoes.fill = GridBagConstraints.HORIZONTAL;
        restricoes.weightx = 1;

        adicionarLinha(formulario, restricoes, 0, "Senha atual:", campoAtual);
        adicionarLinha(formulario, restricoes, 1, "Nova senha:", campoNova);
        adicionarLinha(formulario, restricoes, 2, "Confirmar nova senha:", campoConfirmacao);

        restricoes.gridx = 0;
        restricoes.gridy = 3;
        restricoes.gridwidth = 2;
        formulario.add(status, restricoes);

        botaoCancelar.addActionListener(evento -> dispose());
        botaoSalvar.addActionListener(evento -> salvar());
        getRootPane().setDefaultButton(botaoSalvar);

        JPanel botoes = new JPanel();
        botoes.add(botaoCancelar);
        botoes.add(botaoSalvar);

        setLayout(new BorderLayout());
        add(formulario, BorderLayout.CENTER);
        add(botoes, BorderLayout.SOUTH);

        setPreferredSize(new Dimension(420, 240));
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

    private void salvar() {
        char[] atual = campoAtual.getPassword();
        char[] nova = campoNova.getPassword();
        char[] confirmacao = campoConfirmacao.getPassword();

        String senhaAtual;
        String senhaNova;
        try {
            if (atual.length == 0 || nova.length == 0) {
                JOptionPane.showMessageDialog(this,
                        "Preencha a senha atual e a nova senha.", "PASSGUARDIAN",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (!Arrays.equals(nova, confirmacao)) {
                JOptionPane.showMessageDialog(this,
                        "As novas senhas não conferem.", "PASSGUARDIAN",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }
            senhaAtual = new String(atual);
            senhaNova = new String(nova);
        } finally {
            Arrays.fill(atual, '\0');
            Arrays.fill(nova, '\0');
            Arrays.fill(confirmacao, '\0');
        }

        bloquear(true, "Alterando a senha mestra...");

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                controller.alterarSenha(sessao, senhaAtual, senhaNova);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    UiUtils.info(AlterarSenhaDialog.this, "Senha mestra alterada com sucesso.");
                    dispose();
                } catch (InterruptedException excecao) {
                    Thread.currentThread().interrupt();
                    bloquear(false, "Operação interrompida.");
                } catch (ExecutionException excecao) {
                    bloquear(false, " ");
                    UiUtils.erro(AlterarSenhaDialog.this,
                            excecao.getCause() == null ? excecao : excecao.getCause());
                }
            }
        }.execute();
    }

    private void bloquear(boolean bloqueado, String mensagem) {
        campoAtual.setEnabled(!bloqueado);
        campoNova.setEnabled(!bloqueado);
        campoConfirmacao.setEnabled(!bloqueado);
        botaoCancelar.setEnabled(!bloqueado);
        botaoSalvar.setEnabled(!bloqueado);
        status.setText(mensagem);
        setCursor(bloqueado
                ? Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR)
                : Cursor.getDefaultCursor());
    }
}

package br.com.passwarriors.passguardian.ui.screens;

import br.com.passwarriors.passguardian.controller.AutenticacaoController;
import br.com.passwarriors.passguardian.controller.CategoriaController;
import br.com.passwarriors.passguardian.controller.CofreController;
import br.com.passwarriors.passguardian.controller.CredencialController;
import br.com.passwarriors.passguardian.service.SessaoUsuario;
import br.com.passwarriors.passguardian.ui.components.UiUtils;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Arrays;
import java.util.concurrent.ExecutionException;

/**
 * Tela de autenticação. As operações com Argon2id rodam fora da EDT.
 */
public final class LoginFrame extends JFrame {

    private final AutenticacaoController autenticacaoController;
    private final CofreController cofreController;
    private final CategoriaController categoriaController;
    private final CredencialController credencialController;

    private final JTextField campoEmail = new JTextField(22);
    private final JPasswordField campoSenha = new JPasswordField(22);
    private final JButton botaoEntrar = new JButton("Entrar");
    private final JButton botaoCadastrar = new JButton("Criar conta");
    private final JLabel status = new JLabel(" ");

    public LoginFrame(AutenticacaoController autenticacaoController,
                      CofreController cofreController,
                      CategoriaController categoriaController,
                      CredencialController credencialController) {
        super("PASSGUARDIAN — Entrar");
        this.autenticacaoController = autenticacaoController;
        this.cofreController = cofreController;
        this.categoriaController = categoriaController;
        this.credencialController = credencialController;

        montarInterface();
    }

    private void montarInterface() {
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JLabel titulo = new JLabel("PASSGUARDIAN");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 26f));
        titulo.setHorizontalAlignment(JLabel.CENTER);

        JLabel subtitulo = new JLabel("Seu gerenciador de senhas local");
        subtitulo.setHorizontalAlignment(JLabel.CENTER);
        subtitulo.setEnabled(false);

        JPanel cabecalho = new JPanel(new BorderLayout());
        cabecalho.setBorder(BorderFactory.createEmptyBorder(24, 16, 12, 16));
        cabecalho.add(titulo, BorderLayout.NORTH);
        cabecalho.add(subtitulo, BorderLayout.SOUTH);

        JPanel formulario = new JPanel(new GridBagLayout());
        formulario.setBorder(BorderFactory.createEmptyBorder(8, 28, 8, 28));

        GridBagConstraints restricoes = new GridBagConstraints();
        restricoes.insets = new Insets(5, 5, 5, 5);
        restricoes.anchor = GridBagConstraints.WEST;
        restricoes.fill = GridBagConstraints.HORIZONTAL;
        restricoes.weightx = 1;

        restricoes.gridx = 0;
        restricoes.gridy = 0;
        restricoes.weightx = 0;
        formulario.add(new JLabel("E-mail:"), restricoes);
        restricoes.gridx = 1;
        restricoes.weightx = 1;
        formulario.add(campoEmail, restricoes);

        restricoes.gridx = 0;
        restricoes.gridy = 1;
        restricoes.weightx = 0;
        formulario.add(new JLabel("Senha mestra:"), restricoes);
        restricoes.gridx = 1;
        restricoes.weightx = 1;
        formulario.add(campoSenha, restricoes);

        botaoEntrar.addActionListener(evento -> entrar());
        botaoCadastrar.addActionListener(evento -> cadastrar());
        getRootPane().setDefaultButton(botaoEntrar);

        JPanel botoes = new JPanel();
        botoes.add(botaoCadastrar);
        botoes.add(botaoEntrar);

        status.setHorizontalAlignment(JLabel.CENTER);

        JPanel rodape = new JPanel(new BorderLayout());
        rodape.setBorder(BorderFactory.createEmptyBorder(0, 16, 12, 16));
        rodape.add(status, BorderLayout.NORTH);
        rodape.add(botoes, BorderLayout.CENTER);

        setLayout(new BorderLayout());
        add(cabecalho, BorderLayout.NORTH);
        add(formulario, BorderLayout.CENTER);
        add(rodape, BorderLayout.SOUTH);

        setPreferredSize(new Dimension(430, 330));
        pack();
        setLocationRelativeTo(null);
        setResizable(false);
    }

    private void entrar() {
        String email = campoEmail.getText().trim();
        char[] caracteres = campoSenha.getPassword();
        String senha = new String(caracteres);
        Arrays.fill(caracteres, '\0');

        if (email.isEmpty() || senha.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Informe e-mail e senha.", "PASSGUARDIAN",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        bloquear(true, "Autenticando...");

        new SwingWorker<SessaoUsuario, Void>() {
            @Override
            protected SessaoUsuario doInBackground() {
                return autenticacaoController.entrar(email, senha);
            }

            @Override
            protected void done() {
                try {
                    SessaoUsuario sessao = get();
                    abrirPrincipal(sessao);
                } catch (InterruptedException excecao) {
                    Thread.currentThread().interrupt();
                    bloquear(false, "Operação interrompida.");
                } catch (ExecutionException excecao) {
                    bloquear(false, " ");
                    UiUtils.erro(LoginFrame.this,
                            excecao.getCause() == null ? excecao : excecao.getCause());
                }
            }
        }.execute();
    }

    private void cadastrar() {
        CadastroDialog.DadosCadastro dados = CadastroDialog.mostrar(this);
        if (dados == null) {
            return;
        }

        bloquear(true, "Criando conta...");

        new SwingWorker<SessaoUsuario, Void>() {
            @Override
            protected SessaoUsuario doInBackground() {
                return autenticacaoController.cadastrar(
                        dados.nome(), dados.email(), dados.senha());
            }

            @Override
            protected void done() {
                try {
                    SessaoUsuario sessao = get();
                    abrirPrincipal(sessao);
                } catch (InterruptedException excecao) {
                    Thread.currentThread().interrupt();
                    bloquear(false, "Operação interrompida.");
                } catch (ExecutionException excecao) {
                    bloquear(false, " ");
                    UiUtils.erro(LoginFrame.this,
                            excecao.getCause() == null ? excecao : excecao.getCause());
                }
            }
        }.execute();
    }

    private void bloquear(boolean bloqueado, String mensagem) {
        botaoEntrar.setEnabled(!bloqueado);
        botaoCadastrar.setEnabled(!bloqueado);
        campoEmail.setEnabled(!bloqueado);
        campoSenha.setEnabled(!bloqueado);
        status.setText(mensagem);
    }

    private void abrirPrincipal(SessaoUsuario sessao) {
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        dispose();
        new MainFrame(autenticacaoController, cofreController,
                categoriaController, credencialController, sessao).setVisible(true);
    }
}

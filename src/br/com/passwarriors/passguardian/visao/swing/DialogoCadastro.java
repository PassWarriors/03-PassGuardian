package br.com.passwarriors.passguardian.visao.swing;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.security.GeneralSecurityException;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import javax.swing.AbstractAction;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;

import br.com.passwarriors.passguardian.controle.PassGuardianController;

/**
 * Diálogo modal de criação de conta.
 */
@SuppressWarnings({"serial", "this-escape"})
public class DialogoCadastro extends JDialog {

    private final PassGuardianController controller;
    private final Consumer<String> aoCriar;

    private final JTextField nome = EstiloSwing.campo(20);
    private final JTextField email = EstiloSwing.campo(20);
    private final JPasswordField senha = EstiloSwing.campoSenha(20);
    private final JPasswordField confirmacao = EstiloSwing.campoSenha(20);
    private final JCheckBox mostrar = new JCheckBox("Mostrar senhas");
    private final JLabel mensagem = new JLabel(" ");
    private final JButton criar = EstiloSwing.primario("Criar conta");
    private final JButton cancelar = EstiloSwing.secundario("Cancelar");

    private boolean enviando;

    public DialogoCadastro(Window dono, PassGuardianController controller,
                           Consumer<String> aoCriar) {
        super(dono, "Criar conta", ModalityType.APPLICATION_MODAL);
        this.controller = controller;
        this.aoCriar = aoCriar;

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);
        setContentPane(criarConteudo());
        getRootPane().setDefaultButton(criar);

        criar.addActionListener(e -> salvar());
        cancelar.addActionListener(e -> fechar());
        mostrar.addActionListener(e -> {
            char eco = mostrar.isSelected() ? (char) 0 : '•';
            senha.setEchoChar(eco);
            confirmacao.setEchoChar(eco);
        });

        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "fechar");
        getRootPane().getActionMap().put("fechar", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                fechar();
            }
        });

        pack();
        setLocationRelativeTo(dono);
    }

    private JPanel criarConteudo() {
        JPanel conteudo = new JPanel();
        conteudo.setBackground(EstiloSwing.SUPERFICIE);
        conteudo.setLayout(new BoxLayout(conteudo, BoxLayout.Y_AXIS));
        conteudo.setBorder(new EmptyBorder(28, 32, 24, 32));
        conteudo.setPreferredSize(new Dimension(450, 560));

        JLabel titulo = EstiloSwing.titulo("Criar conta", 24, EstiloSwing.PRIMARIA);
        titulo.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitulo = new JLabel("Sua senha mestra protege todo o cofre.");
        subtitulo.setFont(EstiloSwing.fonte(13, Font.PLAIN));
        subtitulo.setForeground(EstiloSwing.TEXTO_SUAVE);
        subtitulo.setAlignmentX(Component.LEFT_ALIGNMENT);

        mostrar.setOpaque(false);
        mostrar.setFont(EstiloSwing.fonte(12, Font.PLAIN));
        mostrar.setForeground(EstiloSwing.TEXTO_SUAVE);
        mostrar.setFocusPainted(false);
        mostrar.setAlignmentX(Component.LEFT_ALIGNMENT);

        mensagem.setFont(EstiloSwing.fonte(12, Font.PLAIN));
        mensagem.setForeground(EstiloSwing.PERIGO);
        mensagem.setAlignmentX(Component.LEFT_ALIGNMENT);
        mensagem.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botoes.setOpaque(false);
        botoes.setAlignmentX(Component.LEFT_ALIGNMENT);
        botoes.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        botoes.add(cancelar);
        botoes.add(criar);

        conteudo.add(titulo);
        conteudo.add(Box.createVerticalStrut(6));
        conteudo.add(subtitulo);
        conteudo.add(Box.createVerticalStrut(24));

        adicionarCampo(conteudo, "Nome", nome, 14);
        adicionarCampo(conteudo, "E-mail", email, 14);
        adicionarCampo(conteudo, "Senha mestra", senha, 4);

        JLabel dica = new JLabel("Use pelo menos 8 caracteres.");
        dica.setFont(EstiloSwing.fonte(11, Font.PLAIN));
        dica.setForeground(EstiloSwing.TEXTO_SUAVE);
        dica.setAlignmentX(Component.LEFT_ALIGNMENT);
        conteudo.add(dica);
        conteudo.add(Box.createVerticalStrut(14));

        adicionarCampo(conteudo, "Confirmar senha", confirmacao, 4);
        conteudo.add(mostrar);
        conteudo.add(Box.createVerticalStrut(6));
        conteudo.add(mensagem);
        conteudo.add(Box.createVerticalGlue());
        conteudo.add(botoes);

        return conteudo;
    }

    private void adicionarCampo(JPanel conteudo, String texto, JTextField campo,
                                int espacoDepois) {
        JLabel rotulo = new JLabel(texto);
        rotulo.setFont(EstiloSwing.fonte(12, Font.BOLD));
        rotulo.setForeground(EstiloSwing.TEXTO_SUAVE);
        rotulo.setAlignmentX(Component.LEFT_ALIGNMENT);

        campo.setAlignmentX(Component.LEFT_ALIGNMENT);
        campo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));

        conteudo.add(rotulo);
        conteudo.add(Box.createVerticalStrut(6));
        conteudo.add(campo);
        conteudo.add(Box.createVerticalStrut(espacoDepois));
    }

    private void salvar() {
        if (enviando) {
            return;
        }

        String textoNome = nome.getText().trim();
        String textoEmail = email.getText().trim();
        char[] senhaDigitada = senha.getPassword();
        char[] confirmacaoDigitada = confirmacao.getPassword();

        String textoSenha = new String(senhaDigitada);
        String textoConfirmacao = new String(confirmacaoDigitada);

        if (textoNome.isEmpty() || textoEmail.isEmpty() || textoSenha.isEmpty()) {
            mostrarErro("Preencha nome, e-mail e senha mestra.");
            return;
        }

        if (!textoSenha.equals(textoConfirmacao)) {
            mostrarErro("As senhas não coincidem.");
            return;
        }

        setEnviando(true);
        mensagem.setText(" ");

        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() throws Exception {
                return controller.cadastrarUsuario(textoNome, textoEmail, textoSenha);
            }

            @Override
            protected void done() {
                try {
                    if (get()) {
                        limparCampos();
                        dispose();
                        aoCriar.accept(textoEmail);
                    } else {
                        mostrarErro("Não foi possível criar a conta.");
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    mostrarErro("Operação interrompida.");
                } catch (ExecutionException e) {
                    tratarErro(e.getCause());
                } finally {
                    Arrays.fill(senhaDigitada, '\0');
                    Arrays.fill(confirmacaoDigitada, '\0');
                    setEnviando(false);
                }
            }
        }.execute();
    }

    private void tratarErro(Throwable causa) {
        if (causa instanceof IllegalArgumentException) {
            mostrarErro(causa.getMessage());
        } else if (causa instanceof SQLException || causa instanceof GeneralSecurityException) {
            EstiloSwing.erro(this, "Erro ao criar conta: " + causa.getMessage());
        } else {
            EstiloSwing.erro(this, "Erro inesperado: " + causa.getMessage());
        }
    }

    private void mostrarErro(String texto) {
        mensagem.setForeground(EstiloSwing.PERIGO);
        mensagem.setText(texto == null || texto.isBlank() ? " " : texto);
    }

    private void setEnviando(boolean enviando) {
        this.enviando = enviando;
        nome.setEnabled(!enviando);
        email.setEnabled(!enviando);
        senha.setEnabled(!enviando);
        confirmacao.setEnabled(!enviando);
        mostrar.setEnabled(!enviando);
        cancelar.setEnabled(!enviando);
        criar.setEnabled(!enviando);
        criar.setText(enviando ? "Criando..." : "Criar conta");
    }

    private void limparCampos() {
        nome.setText("");
        email.setText("");
        senha.setText("");
        confirmacao.setText("");
    }

    private void fechar() {
        if (enviando) {
            return;
        }
        limparCampos();
        dispose();
    }
}

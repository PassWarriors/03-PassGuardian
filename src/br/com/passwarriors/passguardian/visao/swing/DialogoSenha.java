package br.com.passwarriors.passguardian.visao.swing;

import java.awt.BorderLayout;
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
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;

import br.com.passwarriors.passguardian.controle.PassGuardianController;
import br.com.passwarriors.passguardian.modelo.Senha;

/**
 * Diálogo de cadastro e edição de senhas.
 */
@SuppressWarnings({"serial", "this-escape"})
public class DialogoSenha extends JDialog {

    private final PassGuardianController controller;
    private final Senha senhaExistente;

    private final JTextField servico = EstiloSwing.campo(20);
    private final JTextField login = EstiloSwing.campo(20);
    private final JPasswordField senha = EstiloSwing.campoSenha(20);
    private final JCheckBox mostrar = new JCheckBox("Mostrar");
    private final JTextArea observacoes = new JTextArea(3, 20);
    private final JLabel mensagem = new JLabel(" ");
    private final JButton salvar = EstiloSwing.primario("Salvar");
    private final JButton cancelar = EstiloSwing.secundario("Cancelar");

    private boolean salvo;
    private String servicoSalvo;
    private String loginSalvo;

    public DialogoSenha(Window dono, PassGuardianController controller,
                        Senha senhaExistente) {
        super(dono, senhaExistente == null ? "Nova senha" : "Editar senha",
                ModalityType.APPLICATION_MODAL);
        this.controller = controller;
        this.senhaExistente = senhaExistente;

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);
        setContentPane(criarConteudo());
        getRootPane().setDefaultButton(salvar);

        salvar.addActionListener(e -> salvarSenha());
        cancelar.addActionListener(e -> fechar());
        mostrar.addActionListener(e ->
                senha.setEchoChar(mostrar.isSelected() ? (char) 0 : '•'));

        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "fechar");
        getRootPane().getActionMap().put("fechar", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                fechar();
            }
        });

        if (senhaExistente != null) {
            servico.setText(senhaExistente.getServico());
            login.setText(senhaExistente.getLogin());
            observacoes.setText(senhaExistente.getObservacoes());
        }

        pack();
        setLocationRelativeTo(dono);
    }

    private JPanel criarConteudo() {
        boolean edicao = senhaExistente != null;

        JPanel conteudo = new JPanel();
        conteudo.setBackground(EstiloSwing.SUPERFICIE);
        conteudo.setLayout(new BoxLayout(conteudo, BoxLayout.Y_AXIS));
        conteudo.setBorder(new EmptyBorder(26, 30, 22, 30));
        conteudo.setPreferredSize(new Dimension(480, 590));

        JLabel titulo = EstiloSwing.titulo(
                edicao ? "Editar senha" : "Nova senha",
                22, EstiloSwing.PRIMARIA);
        titulo.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitulo = new JLabel(edicao
                ? "Altere os dados ou defina uma nova senha."
                : "Preencha os dados que serão guardados no cofre.");
        subtitulo.setFont(EstiloSwing.fonte(13, Font.PLAIN));
        subtitulo.setForeground(EstiloSwing.TEXTO_SUAVE);
        subtitulo.setAlignmentX(Component.LEFT_ALIGNMENT);

        mostrar.setOpaque(false);
        mostrar.setFont(EstiloSwing.fonte(12, Font.PLAIN));
        mostrar.setForeground(EstiloSwing.TEXTO_SUAVE);
        mostrar.setFocusPainted(false);

        JPanel linhaSenha = new JPanel(new BorderLayout(10, 0));
        linhaSenha.setOpaque(false);
        linhaSenha.setAlignmentX(Component.LEFT_ALIGNMENT);
        linhaSenha.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        senha.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        linhaSenha.add(senha, BorderLayout.CENTER);
        linhaSenha.add(mostrar, BorderLayout.EAST);

        observacoes.setFont(EstiloSwing.fonte(14, Font.PLAIN));
        observacoes.setForeground(EstiloSwing.TEXTO);
        observacoes.setCaretColor(EstiloSwing.TEXTO);
        observacoes.setBackground(EstiloSwing.SUPERFICIE);
        observacoes.setLineWrap(true);
        observacoes.setWrapStyleWord(true);
        observacoes.setBorder(new EmptyBorder(8, 10, 8, 10));

        JScrollPane rolagemObservacoes = new JScrollPane(observacoes);
        rolagemObservacoes.setBorder(new LineBorder(EstiloSwing.BORDA, 1, true));
        rolagemObservacoes.getViewport().setBackground(EstiloSwing.SUPERFICIE);
        rolagemObservacoes.setAlignmentX(Component.LEFT_ALIGNMENT);
        rolagemObservacoes.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90));
        rolagemObservacoes.setPreferredSize(new Dimension(0, 86));

        mensagem.setFont(EstiloSwing.fonte(12, Font.PLAIN));
        mensagem.setForeground(EstiloSwing.PERIGO);
        mensagem.setAlignmentX(Component.LEFT_ALIGNMENT);
        mensagem.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botoes.setOpaque(false);
        botoes.setAlignmentX(Component.LEFT_ALIGNMENT);
        botoes.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        botoes.add(cancelar);
        botoes.add(salvar);

        JLabel dicaSenha = new JLabel(edicao
                ? "Deixe em branco para manter a senha atual."
                : "A senha será cifrada com AES-256-GCM.");
        dicaSenha.setFont(EstiloSwing.fonte(11, Font.PLAIN));
        dicaSenha.setForeground(EstiloSwing.TEXTO_SUAVE);
        dicaSenha.setAlignmentX(Component.LEFT_ALIGNMENT);

        conteudo.add(titulo);
        conteudo.add(Box.createVerticalStrut(6));
        conteudo.add(subtitulo);
        conteudo.add(Box.createVerticalStrut(22));

        adicionarCampo(conteudo, "Serviço", servico, 12);
        adicionarCampo(conteudo, "Login / e-mail", login, 12);

        JLabel rotuloSenha = new JLabel(edicao ? "Nova senha (opcional)" : "Senha");
        rotuloSenha.setFont(EstiloSwing.fonte(12, Font.BOLD));
        rotuloSenha.setForeground(EstiloSwing.TEXTO_SUAVE);
        rotuloSenha.setAlignmentX(Component.LEFT_ALIGNMENT);
        conteudo.add(rotuloSenha);
        conteudo.add(Box.createVerticalStrut(6));
        conteudo.add(linhaSenha);
        conteudo.add(Box.createVerticalStrut(4));
        conteudo.add(dicaSenha);
        conteudo.add(Box.createVerticalStrut(12));

        JLabel rotuloObservacoes = new JLabel("Observações (opcional)");
        rotuloObservacoes.setFont(EstiloSwing.fonte(12, Font.BOLD));
        rotuloObservacoes.setForeground(EstiloSwing.TEXTO_SUAVE);
        rotuloObservacoes.setAlignmentX(Component.LEFT_ALIGNMENT);
        conteudo.add(rotuloObservacoes);
        conteudo.add(Box.createVerticalStrut(6));
        conteudo.add(rolagemObservacoes);
        conteudo.add(Box.createVerticalStrut(8));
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

    /**
     * Exibe o diálogo e informa se a senha foi salva.
     */
    public boolean mostrar() {
        setVisible(true);
        return salvo;
    }

    public String getServicoSalvo() {
        return servicoSalvo;
    }

    public String getLoginSalvo() {
        return loginSalvo;
    }

    private void salvarSenha() {
        String textoServico = servico.getText().trim();
        String textoLogin = login.getText().trim();
        String textoObservacoes = observacoes.getText().trim();
        char[] senhaDigitada = senha.getPassword();
        String textoSenha = new String(senhaDigitada);

        try {
            if (textoServico.isEmpty() || textoLogin.isEmpty()) {
                mostrarErro("Preencha o serviço e o login.");
                return;
            }

            if (senhaExistente == null && textoSenha.isEmpty()) {
                mostrarErro("Informe a senha.");
                return;
            }

            boolean resultado;

            if (senhaExistente == null) {
                resultado = controller.adicionarSenha(
                        textoServico, textoLogin, textoSenha, textoObservacoes);
            } else {
                resultado = controller.atualizarSenhaCompleta(
                        senhaExistente.getId(), textoServico, textoLogin,
                        textoSenha, textoObservacoes);
            }

            if (resultado) {
                servicoSalvo = textoServico;
                loginSalvo = textoLogin;
                salvo = true;
                limparSenha();
                dispose();
            } else {
                mostrarErro("Não foi possível salvar a senha.");
            }
        } catch (IllegalArgumentException e) {
            mostrarErro(e.getMessage());
        } catch (SQLException | GeneralSecurityException e) {
            EstiloSwing.erro(this, "Erro ao salvar senha: " + e.getMessage());
        } finally {
            Arrays.fill(senhaDigitada, '\0');
        }
    }

    private void mostrarErro(String texto) {
        mensagem.setForeground(EstiloSwing.PERIGO);
        mensagem.setText(texto == null || texto.isBlank() ? " " : texto);
    }

    private void limparSenha() {
        char[] valor = senha.getPassword();
        Arrays.fill(valor, '\0');
        senha.setText("");
    }

    private void fechar() {
        limparSenha();
        dispose();
    }
}

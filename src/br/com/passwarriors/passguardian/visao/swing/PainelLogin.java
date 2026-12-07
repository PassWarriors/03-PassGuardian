package br.com.passwarriors.passguardian.visao.swing;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.util.Arrays;
import java.util.function.BiConsumer;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

/**
 * Tela de login do PassGuardian.
 */
@SuppressWarnings({"serial", "this-escape"})
public class PainelLogin extends JPanel {

    private final JTextField email = EstiloSwing.campo(20);
    private final JPasswordField senha = EstiloSwing.campoSenha(20);
    private final JButton entrar = EstiloSwing.primario("Entrar");
    private final JButton criarConta = EstiloSwing.link("Criar conta");
    private final JLabel mensagem = new JLabel(" ");

    private BiConsumer<String, char[]> aoEntrar;
    private Runnable aoAbrirCadastro;
    private boolean carregando;

    public PainelLogin() {
        setLayout(new BorderLayout());
        setBackground(EstiloSwing.SUPERFICIE);

        add(new PainelMarca(), BorderLayout.WEST);
        add(criarAreaFormulario(), BorderLayout.CENTER);

        entrar.addActionListener(e -> dispararLogin());
        criarConta.addActionListener(e -> {
            if (!carregando && aoAbrirCadastro != null) {
                aoAbrirCadastro.run();
            }
        });
        email.addActionListener(e -> senha.requestFocusInWindow());
    }

    private JPanel criarAreaFormulario() {
        JPanel area = new JPanel(new GridBagLayout());
        area.setBackground(EstiloSwing.SUPERFICIE);
        area.setBorder(new EmptyBorder(32, 32, 32, 32));

        JPanel formulario = new JPanel();
        formulario.setOpaque(false);
        formulario.setLayout(new BoxLayout(formulario, BoxLayout.Y_AXIS));
        formulario.setPreferredSize(new Dimension(380, 500));

        JLabel titulo = EstiloSwing.titulo("Bem-vindo de volta", 28, EstiloSwing.PRIMARIA);
        titulo.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitulo = new JLabel("Entre para acessar o seu cofre de senhas.");
        subtitulo.setFont(EstiloSwing.fonte(14, Font.PLAIN));
        subtitulo.setForeground(EstiloSwing.TEXTO_SUAVE);
        subtitulo.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel rotuloEmail = rotulo("E-mail");
        configurarCampo(email);

        JLabel rotuloSenha = rotulo("Senha mestra");
        configurarCampo(senha);

        mensagem.setFont(EstiloSwing.fonte(12, Font.PLAIN));
        mensagem.setForeground(EstiloSwing.PERIGO);
        mensagem.setAlignmentX(Component.LEFT_ALIGNMENT);
        mensagem.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));

        entrar.setAlignmentX(Component.LEFT_ALIGNMENT);
        entrar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));

        JPanel linhaCadastro = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 0));
        linhaCadastro.setOpaque(false);
        linhaCadastro.setAlignmentX(Component.LEFT_ALIGNMENT);
        linhaCadastro.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));

        JLabel textoCadastro = new JLabel("Ainda não tem uma conta?");
        textoCadastro.setFont(EstiloSwing.fonte(13, Font.PLAIN));
        textoCadastro.setForeground(EstiloSwing.TEXTO_SUAVE);
        linhaCadastro.add(textoCadastro);
        linhaCadastro.add(criarConta);

        JLabel versao = new JLabel("PassGuardian " + EstiloSwing.VERSAO);
        versao.setFont(EstiloSwing.fonte(11, Font.PLAIN));
        versao.setForeground(EstiloSwing.TEXTO_SUAVE);
        versao.setAlignmentX(Component.LEFT_ALIGNMENT);

        formulario.add(titulo);
        formulario.add(Box.createVerticalStrut(6));
        formulario.add(subtitulo);
        formulario.add(Box.createVerticalStrut(30));
        formulario.add(rotuloEmail);
        formulario.add(Box.createVerticalStrut(6));
        formulario.add(email);
        formulario.add(Box.createVerticalStrut(14));
        formulario.add(rotuloSenha);
        formulario.add(Box.createVerticalStrut(6));
        formulario.add(senha);
        formulario.add(Box.createVerticalStrut(6));
        formulario.add(mensagem);
        formulario.add(Box.createVerticalStrut(10));
        formulario.add(entrar);
        formulario.add(Box.createVerticalStrut(18));
        formulario.add(linhaCadastro);
        formulario.add(Box.createVerticalGlue());
        formulario.add(versao);

        area.add(formulario, new GridBagConstraints());
        return area;
    }

    private JLabel rotulo(String texto) {
        JLabel rotulo = new JLabel(texto);
        rotulo.setFont(EstiloSwing.fonte(12, Font.BOLD));
        rotulo.setForeground(EstiloSwing.TEXTO_SUAVE);
        rotulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        return rotulo;
    }

    private void configurarCampo(JTextField campo) {
        campo.setAlignmentX(Component.LEFT_ALIGNMENT);
        campo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
    }

    private void dispararLogin() {
        if (carregando || aoEntrar == null) {
            return;
        }

        String textoEmail = email.getText().trim();
        char[] senhaDigitada = senha.getPassword();

        if (textoEmail.isEmpty() || senhaDigitada.length == 0) {
            Arrays.fill(senhaDigitada, '\0');
            mostrarErro("Informe e-mail e senha.");
            return;
        }

        mensagem.setText(" ");
        aoEntrar.accept(textoEmail, senhaDigitada);
    }

    public void setAoEntrar(BiConsumer<String, char[]> aoEntrar) {
        this.aoEntrar = aoEntrar;
    }

    public void setAoAbrirCadastro(Runnable aoAbrirCadastro) {
        this.aoAbrirCadastro = aoAbrirCadastro;
    }

    public JButton getBotaoEntrar() {
        return entrar;
    }

    public void definirEmail(String valor) {
        email.setText(valor == null ? "" : valor);
    }

    public void limparSenha() {
        char[] valor = senha.getPassword();
        Arrays.fill(valor, '\0');
        senha.setText("");
    }

    public void limparTudo() {
        email.setText("");
        limparSenha();
        mensagem.setText(" ");
        senha.requestFocusInWindow();
    }

    public void focarEmail() {
        SwingUtilities.invokeLater(email::requestFocusInWindow);
    }

    public void focarSenha() {
        SwingUtilities.invokeLater(senha::requestFocusInWindow);
    }

    public void limparMensagem() {
        mensagem.setText(" ");
    }

    public void mostrarErro(String texto) {
        mensagem.setForeground(EstiloSwing.PERIGO);
        mensagem.setText(texto == null || texto.isBlank() ? " " : texto);
        focarSenha();
    }

    public void mostrarSucesso(String texto) {
        mensagem.setForeground(EstiloSwing.DESTAQUE);
        mensagem.setText(texto == null || texto.isBlank() ? " " : texto);
    }

    public void setCarregando(boolean carregando) {
        this.carregando = carregando;
        email.setEnabled(!carregando);
        senha.setEnabled(!carregando);
        entrar.setEnabled(!carregando);
        criarConta.setEnabled(!carregando);
        entrar.setText(carregando ? "Entrando..." : "Entrar");
    }

    /**
     * Coluna de identidade visual exibida à esquerda do login.
     */
    private static final class PainelMarca extends JPanel {

        private PainelMarca() {
            setOpaque(false);
            setPreferredSize(new Dimension(400, 0));
            setLayout(new GridBagLayout());

            JPanel conteudo = new JPanel();
            conteudo.setOpaque(false);
            conteudo.setLayout(new BoxLayout(conteudo, BoxLayout.Y_AXIS));

            JLabel icone = new JLabel(EstiloSwing.iconeEscudo(76, Color.WHITE));
            icone.setAlignmentX(Component.LEFT_ALIGNMENT);

            JLabel titulo = new JLabel("PassGuardian");
            titulo.setFont(EstiloSwing.fonte(31, Font.BOLD));
            titulo.setForeground(Color.WHITE);
            titulo.setAlignmentX(Component.LEFT_ALIGNMENT);

            JLabel frase = new JLabel("Suas senhas, sob controle.");
            frase.setFont(EstiloSwing.fonte(16, Font.PLAIN));
            frase.setForeground(new Color(255, 255, 255, 220));
            frase.setAlignmentX(Component.LEFT_ALIGNMENT);

            JLabel rodape = new JLabel("Java 21  ·  MySQL 8  ·  AES-256-GCM");
            rodape.setFont(EstiloSwing.fonte(11, Font.PLAIN));
            rodape.setForeground(new Color(255, 255, 255, 160));
            rodape.setAlignmentX(Component.LEFT_ALIGNMENT);

            conteudo.add(icone);
            conteudo.add(Box.createVerticalStrut(18));
            conteudo.add(titulo);
            conteudo.add(Box.createVerticalStrut(8));
            conteudo.add(frase);
            conteudo.add(Box.createVerticalStrut(38));
            conteudo.add(item("Criptografia AES-256-GCM"));
            conteudo.add(Box.createVerticalStrut(12));
            conteudo.add(item("Senha mestra protegida com PBKDF2"));
            conteudo.add(Box.createVerticalStrut(12));
            conteudo.add(item("Credenciais isoladas por usuário"));
            conteudo.add(Box.createVerticalGlue());
            conteudo.add(rodape);

            GridBagConstraints restricoes = new GridBagConstraints();
            restricoes.anchor = GridBagConstraints.WEST;
            restricoes.fill = GridBagConstraints.VERTICAL;
            restricoes.weighty = 1.0;
            restricoes.insets = new Insets(44, 48, 40, 36);
            add(conteudo, restricoes);
        }

        private JLabel item(String texto) {
            JLabel rotulo = new JLabel("•  " + texto);
            rotulo.setFont(EstiloSwing.fonte(13, Font.PLAIN));
            rotulo.setForeground(new Color(255, 255, 255, 205));
            rotulo.setAlignmentX(Component.LEFT_ALIGNMENT);
            return rotulo;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setPaint(new GradientPaint(
                    0, 0, new Color(0x0E2A44),
                    getWidth(), getHeight(), new Color(0x0F766E)
            ));
            g2.fillRect(0, 0, getWidth(), getHeight());

            g2.setColor(new Color(255, 255, 255, 20));
            g2.fillOval(getWidth() - 170, -90, 280, 280);
            g2.setColor(new Color(255, 255, 255, 14));
            g2.fillOval(-130, getHeight() - 190, 310, 310);
            g2.dispose();
        }
    }
}

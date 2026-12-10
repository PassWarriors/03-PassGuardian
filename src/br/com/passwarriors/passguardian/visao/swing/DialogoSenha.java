package br.com.passwarriors.passguardian.visao.swing;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.security.GeneralSecurityException;
import java.sql.SQLException;
import java.util.Arrays;

import javax.swing.AbstractAction;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;

import br.com.passwarriors.passguardian.controle.PassGuardianController;
import br.com.passwarriors.passguardian.modelo.Senha;
import br.com.passwarriors.passguardian.seguranca.Criptografia;

/**
 * Formulário de cadastro e edição de uma senha do cofre.
 */
@SuppressWarnings({"serial", "this-escape"})
public final class DialogoSenha extends JDialog {

    private final PassGuardianController controller;
    private final Senha senhaExistente;

    private final JTextField servico = EstiloSwing.campo(24);
    private final JTextField login = EstiloSwing.campo(24);
    private final JPasswordField senha = EstiloSwing.campoSenha(24);
    private final JTextArea observacoes = new JTextArea(3, 24);
    private final JLabel mensagem = new JLabel(" ");
    private final JButton mostrarSenha = EstiloSwing.botaoIcone(
            Icones.olhoAberto(18, EstiloSwing.TEXTO_SUAVE), "Mostrar senha");
    private final JButton gerarSenha = EstiloSwing.botaoIcone(
            Icones.chave(18, EstiloSwing.DESTAQUE), "Gerar uma senha forte");
    private final JButton salvar;
    private final JButton cancelar = EstiloSwing.secundario("Cancelar");

    private boolean salvo;
    private boolean senhaVisivel;
    private String servicoSalvo;
    private String loginSalvo;

    public DialogoSenha(Window dono, PassGuardianController controller,
                        Senha senhaExistente) {
        super(dono, "PassGuardian", ModalityType.APPLICATION_MODAL);
        this.controller = controller;
        this.senhaExistente = senhaExistente;
        this.salvar = EstiloSwing.primario(
                senhaExistente == null ? "Guardar senha" : "Salvar alterações",
                Icones.check(16, java.awt.Color.WHITE));

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);
        setContentPane(criarConteudo());

        salvar.addActionListener(e -> salvarSenha());
        cancelar.addActionListener(e -> fechar());
        mostrarSenha.addActionListener(e -> alternarSenha());
        gerarSenha.addActionListener(e -> gerarSenhaForte());

        if (senhaExistente != null) {
            servico.setText(senhaExistente.getServico());
            login.setText(senhaExistente.getLogin());
            observacoes.setText(senhaExistente.getObservacoes());
        }

        getRootPane().setDefaultButton(salvar);
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "fechar");
        getRootPane().getActionMap().put("fechar", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                fechar();
            }
        });

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                if (senhaExistente == null) {
                    servico.requestFocusInWindow();
                } else {
                    senha.requestFocusInWindow();
                }
            }

            @Override
            public void windowClosed(WindowEvent e) {
                limparSenha();
            }
        });

        pack();
        setLocationRelativeTo(dono);
    }

    private JPanel criarConteudo() {
        boolean edicao = senhaExistente != null;

        JPanel conteudo = new JPanel(new BorderLayout(0, 18));
        conteudo.setBackground(EstiloSwing.SUPERFICIE);
        conteudo.setBorder(new EmptyBorder(26, 30, 20, 30));
        conteudo.setPreferredSize(new Dimension(540, 580));

        JPanel formulario = new JPanel();
        formulario.setOpaque(false);
        formulario.setLayout(new BoxLayout(formulario, BoxLayout.Y_AXIS));

        JLabel titulo = EstiloSwing.titulo(
                edicao ? "Editar senha" : "Nova senha", 22, EstiloSwing.TEXTO);
        titulo.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitulo = EstiloSwing.texto(
                edicao
                        ? "Atualize os dados deste acesso."
                        : "Guarde os dados de acesso em um só lugar.",
                13, EstiloSwing.TEXTO_SUAVE);
        subtitulo.setAlignmentX(Component.LEFT_ALIGNMENT);

        formulario.add(titulo);
        formulario.add(Box.createVerticalStrut(5));
        formulario.add(subtitulo);
        formulario.add(Box.createVerticalStrut(22));

        adicionarCampo(formulario, "Serviço", servico,
                "Ex.: GitHub, Netflix, banco...");

        adicionarCampo(formulario, "Login ou e-mail", login,
                "O nome de usuário usado neste serviço.");

        JLabel rotuloSenha = EstiloSwing.rotuloCampo(
                edicao ? "Nova senha (opcional)" : "Senha");
        rotuloSenha.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel linhaSenha = new JPanel(new BorderLayout(8, 0));
        linhaSenha.setOpaque(false);
        linhaSenha.setAlignmentX(Component.LEFT_ALIGNMENT);
        linhaSenha.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        linhaSenha.add(senha, BorderLayout.CENTER);

        JPanel acoesSenha = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        acoesSenha.setOpaque(false);
        acoesSenha.add(mostrarSenha);
        acoesSenha.add(gerarSenha);
        linhaSenha.add(acoesSenha, BorderLayout.EAST);

        JLabel dicaSenha = EstiloSwing.texto(
                edicao
                        ? "Deixe em branco para manter a senha atual."
                        : "Prefira uma senha longa e diferente para cada serviço.",
                11, EstiloSwing.TEXTO_FRACO);
        dicaSenha.setAlignmentX(Component.LEFT_ALIGNMENT);

        formulario.add(rotuloSenha);
        formulario.add(Box.createVerticalStrut(7));
        formulario.add(linhaSenha);
        formulario.add(Box.createVerticalStrut(5));
        formulario.add(dicaSenha);
        formulario.add(Box.createVerticalStrut(18));

        JLabel rotuloObservacoes = EstiloSwing.rotuloCampo("Observações (opcional)");
        rotuloObservacoes.setAlignmentX(Component.LEFT_ALIGNMENT);

        EstiloSwing.estilizarArea(observacoes);

        JScrollPane rolagemObservacoes = new JScrollPane(observacoes);
        rolagemObservacoes.setBorder(new LineBorder(EstiloSwing.BORDA, 1, true));
        rolagemObservacoes.getViewport().setBackground(EstiloSwing.SUPERFICIE);
        rolagemObservacoes.setBackground(EstiloSwing.SUPERFICIE);
        rolagemObservacoes.setAlignmentX(Component.LEFT_ALIGNMENT);
        rolagemObservacoes.setMaximumSize(new Dimension(Integer.MAX_VALUE, 92));
        rolagemObservacoes.setPreferredSize(new Dimension(0, 88));
        EstiloSwing.estilizarBarra(rolagemObservacoes);

        formulario.add(rotuloObservacoes);
        formulario.add(Box.createVerticalStrut(7));
        formulario.add(rolagemObservacoes);
        formulario.add(Box.createVerticalStrut(8));

        mensagem.setFont(EstiloSwing.fonte(12, Font.PLAIN));
        mensagem.setForeground(EstiloSwing.PERIGO);
        mensagem.setAlignmentX(Component.LEFT_ALIGNMENT);
        mensagem.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
        formulario.add(mensagem);

        JPanel rodape = new JPanel(new BorderLayout());
        rodape.setOpaque(false);
        rodape.setBorder(new EmptyBorder(14, 0, 0, 0));

        JLabel protecao = new JLabel("Protegido com AES-256-GCM");
        protecao.setFont(EstiloSwing.fonte(11, Font.PLAIN));
        protecao.setForeground(EstiloSwing.TEXTO_FRACO);
        protecao.setIcon(Icones.cadeado(14, EstiloSwing.TEXTO_FRACO));
        protecao.setIconTextGap(6);

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botoes.setOpaque(false);
        botoes.add(cancelar);
        botoes.add(salvar);

        rodape.add(protecao, BorderLayout.WEST);
        rodape.add(botoes, BorderLayout.EAST);

        conteudo.add(formulario, BorderLayout.CENTER);
        conteudo.add(rodape, BorderLayout.SOUTH);

        return conteudo;
    }

    private void adicionarCampo(JPanel formulario, String rotulo,
                                JTextField campo, String dica) {
        JLabel label = EstiloSwing.rotuloCampo(rotulo);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);

        campo.setAlignmentX(Component.LEFT_ALIGNMENT);
        campo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));

        JLabel labelDica = EstiloSwing.texto(dica, 11, EstiloSwing.TEXTO_FRACO);
        labelDica.setAlignmentX(Component.LEFT_ALIGNMENT);

        formulario.add(label);
        formulario.add(Box.createVerticalStrut(7));
        formulario.add(campo);
        formulario.add(Box.createVerticalStrut(4));
        formulario.add(labelDica);
        formulario.add(Box.createVerticalStrut(16));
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
            if (textoServico.isEmpty()) {
                mostrarErro("Informe o serviço.");
                servico.requestFocusInWindow();
                return;
            }

            if (textoLogin.isEmpty()) {
                mostrarErro("Informe o login ou e-mail.");
                login.requestFocusInWindow();
                return;
            }

            if (senhaExistente == null && textoSenha.isEmpty()) {
                mostrarErro("Informe a senha ou gere uma senha forte.");
                senha.requestFocusInWindow();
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
            EstiloSwing.erro(this, "Erro ao salvar a senha: " + e.getMessage());
        } finally {
            Arrays.fill(senhaDigitada, '\0');
        }
    }

    private void gerarSenhaForte() {
        String nova = Criptografia.gerarSenhaAleatoria(20);
        senha.setText(nova);
        senhaVisivel = true;
        senha.setEchoChar((char) 0);
        mostrarSenha.setIcon(Icones.olhoFechado(18, EstiloSwing.DESTAQUE));
        mostrarSenha.setToolTipText("Ocultar senha");
        senha.requestFocusInWindow();
        senha.selectAll();
        mensagem.setText(" ");
    }

    private void alternarSenha() {
        senhaVisivel = !senhaVisivel;
        senha.setEchoChar(senhaVisivel ? (char) 0 : '\u2022');
        mostrarSenha.setIcon(senhaVisivel
                ? Icones.olhoFechado(18, EstiloSwing.DESTAQUE)
                : Icones.olhoAberto(18, EstiloSwing.TEXTO_SUAVE));
        mostrarSenha.setToolTipText(
                senhaVisivel ? "Ocultar senha" : "Mostrar senha");
    }

    private void mostrarErro(String texto) {
        mensagem.setForeground(EstiloSwing.PERIGO);
        mensagem.setText(texto == null || texto.trim().isEmpty() ? " " : texto);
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

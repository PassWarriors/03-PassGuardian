package br.com.passwarriors.passguardian.visao.swing;

import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.Arrays;
import java.util.concurrent.ExecutionException;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingWorker;

import br.com.passwarriors.passguardian.controle.PassGuardianController;

/**
 * Janela principal do PassGuardian.
 *
 * <p>Controla a troca entre a tela de login e a tela de credenciais e mantém
 * a sessão do controlador.</p>
 */
@SuppressWarnings({"serial", "this-escape"})
public class JanelaPrincipal extends JFrame {

    private static final String CARTAO_LOGIN = "login";
    private static final String CARTAO_PRINCIPAL = "principal";

    private final PassGuardianController controller;
    private final CardLayout cartoes = new CardLayout();
    private final JPanel conteudo = new JPanel(cartoes);
    private final PainelLogin painelLogin;
    private final PainelCredenciais painelCredenciais;

    private boolean encerrando;

    public JanelaPrincipal(PassGuardianController controller) {
        super("PassGuardian");
        this.controller = controller;

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setIconImage(EstiloSwing.criarImagemIcone());
        setMinimumSize(new Dimension(940, 620));
        setSize(1040, 700);
        setLocationRelativeTo(null);

        painelLogin = new PainelLogin();
        painelCredenciais = new PainelCredenciais(controller, this::sairDaConta);

        conteudo.setBackground(EstiloSwing.FUNDO);
        conteudo.add(painelLogin, CARTAO_LOGIN);
        conteudo.add(painelCredenciais, CARTAO_PRINCIPAL);
        setContentPane(conteudo);

        painelLogin.setAoEntrar(this::autenticar);
        painelLogin.setAoAbrirCadastro(this::abrirCadastro);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                fecharAplicacao();
            }
        });

        mostrarLogin();
    }

    private void autenticar(String email, char[] senha) {
        if (encerrando) {
            return;
        }

        String senhaTexto = new String(senha);
        painelLogin.setCarregando(true);

        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() throws Exception {
                return controller.login(email, senhaTexto);
            }

            @Override
            protected void done() {
                try {
                    if (get()) {
                        painelLogin.limparSenha();
                        painelLogin.limparMensagem();
                        painelCredenciais.definirUsuario(controller.getNomeUsuario());
                        painelCredenciais.carregarDados();
                        cartoes.show(conteudo, CARTAO_PRINCIPAL);
                        getRootPane().setDefaultButton(null);
                        painelCredenciais.focarBusca();
                    } else {
                        painelLogin.mostrarErro("E-mail ou senha inválidos.");
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    painelLogin.mostrarErro("Operação interrompida.");
                } catch (ExecutionException e) {
                    painelLogin.mostrarErro("Erro ao entrar: " + mensagem(e.getCause()));
                } finally {
                    Arrays.fill(senha, '\0');
                    painelLogin.setCarregando(false);
                }
            }
        }.execute();
    }

    private void abrirCadastro() {
        DialogoCadastro dialogo = new DialogoCadastro(this, controller, email -> {
            painelLogin.definirEmail(email);
            painelLogin.mostrarSucesso("Conta criada! Entre com a nova senha.");
            painelLogin.focarSenha();
        });
        dialogo.setVisible(true);
    }

    private void sairDaConta() {
        boolean confirmado = EstiloSwing.confirmar(
                this, "Deseja sair da conta?", "Sair da conta");

        if (!confirmado) {
            return;
        }

        controller.logout();
        painelCredenciais.limpar();
        mostrarLogin();
    }

    private void mostrarLogin() {
        cartoes.show(conteudo, CARTAO_LOGIN);
        painelLogin.limparSenha();
        painelLogin.setCarregando(false);
        getRootPane().setDefaultButton(painelLogin.getBotaoEntrar());
        painelLogin.focarEmail();
    }

    private void fecharAplicacao() {
        if (encerrando) {
            return;
        }

        boolean confirmado = EstiloSwing.confirmar(
                this, "Deseja encerrar o PassGuardian?", "Encerrar");

        if (!confirmado) {
            return;
        }

        encerrando = true;
        controller.logout();
        painelCredenciais.limpar();
        dispose();
        System.exit(0);
    }

    private String mensagem(Throwable causa) {
        if (causa == null) {
            return "erro desconhecido.";
        }
        return causa.getMessage() == null
                ? causa.getClass().getSimpleName()
                : causa.getMessage();
    }
}

package br.com.passwarriors.passguardian.visao.swing;

import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

import javax.swing.JFrame;

import br.com.passwarriors.passguardian.controle.PassGuardianController;

/**
 * Janela principal do PassGuardian.
 *
 * <p>Abre diretamente na tela de senhas. A autenticação pertence ao
 * sistema externo; esta janela mantém apenas a sessão local do cofre.</p>
 */
@SuppressWarnings({"serial", "this-escape"})
public class JanelaPrincipal extends JFrame {

    private final PassGuardianController controller;
    private final PainelSenhas painelSenhas;

    private boolean encerrando;

    public JanelaPrincipal(PassGuardianController controller) {
        super("PassGuardian");
        this.controller = controller;

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setIconImage(EstiloSwing.criarImagemIcone());
        setMinimumSize(new Dimension(980, 640));
        setSize(1160, 740);
        setLocationRelativeTo(null);
        getContentPane().setBackground(EstiloSwing.FUNDO);

        painelSenhas = new PainelSenhas(controller, this::fecharAplicacao);
        painelSenhas.definirUsuario(controller.getNomeUsuario());
        painelSenhas.carregarDados();
        setContentPane(painelSenhas);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                fecharAplicacao();
            }
        });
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
        controller.encerrarSessao();
        painelSenhas.limpar();
        dispose();
        System.exit(0);
    }
}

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

import javax.swing.AbstractAction;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.border.EmptyBorder;

/**
 * Diálogo simples para pedir um texto ao usuário.
 */
@SuppressWarnings({"serial", "this-escape"})
public final class DialogoEntrada extends JDialog {

    private final JTextField campo;
    private String valor;

    private DialogoEntrada(Window dono, String titulo, String mensagem,
                           String valorInicial) {
        super(dono, "PassGuardian", ModalityType.APPLICATION_MODAL);

        this.campo = EstiloSwing.campo(24);
        this.campo.setText(valorInicial == null ? "" : valorInicial);

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);
        setContentPane(criarConteudo(titulo, mensagem));

        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "cancelar");
        getRootPane().getActionMap().put("cancelar", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                dispose();
            }
        });

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                campo.requestFocusInWindow();
                campo.selectAll();
            }
        });

        pack();
        setLocationRelativeTo(dono);
    }

    public static String solicitar(Component pai, String titulo, String mensagem,
                                   String valorInicial) {
        DialogoEntrada dialogo = new DialogoEntrada(
                EstiloSwing.janelaDe(pai), titulo, mensagem, valorInicial);
        dialogo.setVisible(true);
        return dialogo.valor;
    }

    private JPanel criarConteudo(String titulo, String mensagem) {
        JPanel conteudo = new JPanel(new BorderLayout(0, 16));
        conteudo.setBackground(EstiloSwing.SUPERFICIE);
        conteudo.setBorder(new EmptyBorder(26, 28, 20, 28));
        conteudo.setPreferredSize(new Dimension(460, 210));

        JPanel textos = new JPanel();
        textos.setOpaque(false);
        textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));

        JLabel rotuloTitulo = EstiloSwing.titulo(titulo, 18, EstiloSwing.TEXTO);
        rotuloTitulo.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel rotuloMensagem = new JLabel("<html><body style='width: 360px'>"
                + mensagem.replace("\n", "<br>") + "</body></html>");
        rotuloMensagem.setFont(EstiloSwing.fonte(13, Font.PLAIN));
        rotuloMensagem.setForeground(EstiloSwing.TEXTO_SUAVE);
        rotuloMensagem.setAlignmentX(Component.LEFT_ALIGNMENT);

        textos.add(rotuloTitulo);
        textos.add(Box.createVerticalStrut(8));
        textos.add(rotuloMensagem);

        JPanel centro = new JPanel();
        centro.setOpaque(false);
        centro.setLayout(new BoxLayout(centro, BoxLayout.Y_AXIS));
        centro.add(textos);
        centro.add(Box.createVerticalStrut(16));
        campo.setAlignmentX(Component.LEFT_ALIGNMENT);
        centro.add(campo);

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botoes.setOpaque(false);

        JButton cancelar = EstiloSwing.secundario("Cancelar");
        JButton confirmar = EstiloSwing.primario("Continuar");

        cancelar.addActionListener(e -> dispose());
        confirmar.addActionListener(e -> {
            valor = campo.getText();
            dispose();
        });

        botoes.add(cancelar);
        botoes.add(confirmar);

        conteudo.add(centro, BorderLayout.CENTER);
        conteudo.add(botoes, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(confirmar);

        return conteudo;
    }
}

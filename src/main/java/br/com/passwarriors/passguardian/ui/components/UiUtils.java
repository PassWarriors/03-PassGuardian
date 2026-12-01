package br.com.passwarriors.passguardian.ui.components;

import br.com.passwarriors.passguardian.service.ServiceException;

import javax.swing.JOptionPane;
import java.awt.Component;

/**
 * Mensagens e confirmações padronizadas da interface.
 */
public final class UiUtils {

    private UiUtils() {
    }

    public static void erro(Component pai, Throwable erro) {
        String mensagem = erro instanceof ServiceException && erro.getMessage() != null
                ? erro.getMessage()
                : "Ocorreu um erro inesperado. Tente novamente.";
        JOptionPane.showMessageDialog(pai, mensagem, "PASSGUARDIAN", JOptionPane.ERROR_MESSAGE);
    }

    public static void info(Component pai, String mensagem) {
        JOptionPane.showMessageDialog(pai, mensagem, "PASSGUARDIAN", JOptionPane.INFORMATION_MESSAGE);
    }

    public static boolean confirmar(Component pai, String mensagem) {
        return JOptionPane.showConfirmDialog(
                pai, mensagem, "PASSGUARDIAN",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }
}

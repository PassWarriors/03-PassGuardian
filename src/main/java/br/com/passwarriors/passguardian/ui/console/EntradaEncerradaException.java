package br.com.passwarriors.passguardian.ui.console;

/**
 * Sinaliza que a entrada padrão foi encerrada (por exemplo, Ctrl+D).
 */
public final class EntradaEncerradaException extends RuntimeException {

    public EntradaEncerradaException() {
        super("Entrada encerrada pelo usuário.");
    }

    public EntradaEncerradaException(Throwable causa) {
        super("Entrada encerrada pelo usuário.", causa);
    }
}

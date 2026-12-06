package br.com.passwarriors.passguardian.ui.console;

import br.com.passwarriors.passguardian.service.ServiceException;

/**
 * Comportamentos comuns aos menus autenticados.
 */
abstract class MenuBaseConsole {

    protected final ContextoConsole contexto;
    protected final Terminal terminal;
    protected final EntradaConsole entrada;
    protected final ConsoleView view;

    protected MenuBaseConsole(ContextoConsole contexto) {
        this.contexto = contexto;
        this.terminal = contexto.terminal();
        this.entrada = contexto.entrada();
        this.view = contexto.view();
    }

    /**
     * Exibe uma falha de operação sem revelar detalhes técnicos.
     */
    protected void tratar(RuntimeException excecao) {
        if (excecao instanceof EntradaEncerradaException) {
            throw excecao;
        }
        String mensagem = excecao instanceof ServiceException
                && excecao.getMessage() != null
                && !excecao.getMessage().isBlank()
                ? excecao.getMessage()
                : "Não foi possível concluir a operação.";
        terminal.erro(mensagem);
        entrada.pausar();
    }

    protected void tratarSemPausar(RuntimeException excecao) {
        if (excecao instanceof EntradaEncerradaException) {
            throw excecao;
        }
        String mensagem = excecao instanceof ServiceException
                && excecao.getMessage() != null
                && !excecao.getMessage().isBlank()
                ? excecao.getMessage()
                : "Não foi possível concluir a operação.";
        terminal.erro(mensagem);
    }

    protected void pausar() {
        entrada.pausar();
    }
}

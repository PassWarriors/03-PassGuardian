package br.com.passwarriors.passguardian.ui.console;

import br.com.passwarriors.passguardian.security.password.OpcoesGeracaoSenha;
import br.com.passwarriors.passguardian.security.password.SenhaGerada;

import java.util.List;

/**
 * Fluxo interativo do gerador de senhas.
 *
 * <p>O resultado só é devolvido depois que o usuário confirma o uso. Senhas
 * geradas não são registradas em logs.</p>
 */
public final class GeradorSenhaConsole {

    private final ContextoConsole contexto;
    private final Terminal terminal;
    private final EntradaConsole entrada;
    private final ConsoleView view;

    public GeradorSenhaConsole(ContextoConsole contexto) {
        this.contexto = contexto;
        this.terminal = contexto.terminal();
        this.entrada = contexto.entrada();
        this.view = contexto.view();
    }

    /**
     * Permite configurar, gerar, revisar e aceitar uma senha.
     *
     * @return senha aceita ou {@code null} se o usuário cancelar
     */
    public String gerarParaUso() {
        OpcoesGeracaoSenha opcoes = lerOpcoes();
        if (opcoes == null) {
            return null;
        }

        while (true) {
            SenhaGerada gerada;
            try {
                gerada = contexto.ferramentas().gerar(opcoes);
            } catch (IllegalArgumentException excecao) {
                terminal.erro(excecao.getMessage());
                entrada.pausar();
                return null;
            }

            terminal.limparTela();
            terminal.imprimirCaixa("SENHA GERADA", List.of(
                    "Senha: " + terminal.destaque(gerada.senha()),
                    "",
                    "A senha foi produzida com SecureRandom.",
                    "Ela não é exibida novamente depois desta tela."));
            view.relatorioAnalise(gerada.analise());

            terminal.linhaEmBranco();
            terminal.imprimirln(terminal.opcao(1, "Usar esta senha"));
            terminal.imprimirln(terminal.opcao(2, "Gerar outra com as mesmas opções"));
            terminal.imprimirln(terminal.opcao(0, "Cancelar"));
            terminal.linhaEmBranco();

            int opcao = entrada.lerOpcao(0, 2);
            if (opcao == 0) {
                return null;
            }
            if (opcao == 1) {
                return gerada.senha();
            }
        }
    }

    private OpcoesGeracaoSenha lerOpcoes() {
        int comprimento = OpcoesGeracaoSenha.COMPRIMENTO_PADRAO;
        boolean maiusculas = true;
        boolean minusculas = true;
        boolean numeros = true;
        boolean simbolos = true;

        while (true) {
            terminal.limparTela();
            terminal.tituloSecao("GERADOR DE SENHAS");
            terminal.imprimirln("Comprimento: " + terminal.destaque(String.valueOf(comprimento)));
            terminal.linhaEmBranco();
            terminal.imprimirln(terminal.opcao(1, "Maiúsculas: " + simNao(maiusculas)));
            terminal.imprimirln(terminal.opcao(2, "Minúsculas: " + simNao(minusculas)));
            terminal.imprimirln(terminal.opcao(3, "Números: " + simNao(numeros)));
            terminal.imprimirln(terminal.opcao(4, "Símbolos: " + simNao(simbolos)));
            terminal.linhaEmBranco();
            terminal.imprimirln(terminal.opcao(5, "Gerar senha"));
            terminal.imprimirln(terminal.opcao(0, "Voltar"));
            terminal.linhaEmBranco();

            int opcao = entrada.lerOpcao(0, 5);
            switch (opcao) {
                case 0 -> {
                    return null;
                }
                case 1 -> {
                    maiusculas = alternar(maiusculas);
                    if (semGrupo(maiusculas, minusculas, numeros, simbolos)) {
                        maiusculas = true;
                        avisarGrupoObrigatorio();
                    }
                }
                case 2 -> {
                    minusculas = alternar(minusculas);
                    if (semGrupo(maiusculas, minusculas, numeros, simbolos)) {
                        minusculas = true;
                        avisarGrupoObrigatorio();
                    }
                }
                case 3 -> {
                    numeros = alternar(numeros);
                    if (semGrupo(maiusculas, minusculas, numeros, simbolos)) {
                        numeros = true;
                        avisarGrupoObrigatorio();
                    }
                }
                case 4 -> {
                    simbolos = alternar(simbolos);
                    if (semGrupo(maiusculas, minusculas, numeros, simbolos)) {
                        simbolos = true;
                        avisarGrupoObrigatorio();
                    }
                }
                case 5 -> {
                    comprimento = lerComprimento(comprimento);
                    if (comprimento <= 0) {
                        comprimento = OpcoesGeracaoSenha.COMPRIMENTO_PADRAO;
                        continue;
                    }
                    try {
                        return new OpcoesGeracaoSenha(
                                comprimento, maiusculas, minusculas, numeros, simbolos);
                    } catch (IllegalArgumentException excecao) {
                        terminal.erro(excecao.getMessage());
                        entrada.pausar();
                    }
                }
                default -> {
                    // Inalcançável com a validação de faixa.
                }
            }
        }
    }

    private int lerComprimento(int atual) {
        terminal.linhaEmBranco();
        terminal.imprimirln("Comprimento atual: " + atual);
        String valor = entrada.lerLinha("Novo comprimento (Enter para manter): ").strip();
        if (valor.isEmpty()) {
            return atual;
        }
        try {
            int novo = Integer.parseInt(valor);
            if (novo < OpcoesGeracaoSenha.COMPRIMENTO_MINIMO
                    || novo > OpcoesGeracaoSenha.COMPRIMENTO_MAXIMO) {
                terminal.erro("O comprimento deve estar entre "
                        + OpcoesGeracaoSenha.COMPRIMENTO_MINIMO + " e "
                        + OpcoesGeracaoSenha.COMPRIMENTO_MAXIMO + ".");
                entrada.pausar();
                return atual;
            }
            return novo;
        } catch (NumberFormatException excecao) {
            terminal.erro("Comprimento inválido.");
            entrada.pausar();
            return atual;
        }
    }

    private static boolean alternar(boolean valor) {
        return !valor;
    }

    private static boolean semGrupo(boolean maiusculas, boolean minusculas,
                                    boolean numeros, boolean simbolos) {
        return !maiusculas && !minusculas && !numeros && !simbolos;
    }

    private void avisarGrupoObrigatorio() {
        terminal.atencao("Mantenha pelo menos um grupo de caracteres selecionado.");
        entrada.pausar();
    }

    private static String simNao(boolean valor) {
        return valor ? "Sim" : "Não";
    }
}

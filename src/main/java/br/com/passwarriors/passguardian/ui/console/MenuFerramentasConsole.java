package br.com.passwarriors.passguardian.ui.console;

import br.com.passwarriors.passguardian.security.password.AnaliseSenha;

/**
 * Ferramentas de análise e geração de senhas.
 */
public final class MenuFerramentasConsole extends MenuBaseConsole {

    public MenuFerramentasConsole(ContextoConsole contexto) {
        super(contexto);
    }

    public void executar() {
        while (true) {
            terminal.limparTela();
            terminal.tituloSecao("FERRAMENTAS DE SEGURANÇA");
            terminal.imprimirln(terminal.opcao(1, "Analisar a força de uma senha"));
            terminal.imprimirln(terminal.opcao(2, "Gerar uma senha segura"));
            terminal.imprimirln(terminal.opcao(0, "Voltar"));
            terminal.linhaEmBranco();

            int opcao = entrada.lerOpcao(0, 2);
            switch (opcao) {
                case 0 -> {
                    return;
                }
                case 1 -> analisar();
                case 2 -> gerar();
                default -> {
                    // Inalcançável com a validação de faixa.
                }
            }
        }
    }

    private void analisar() {
        String senha = entrada.lerSenha("Senha a analisar (Enter para voltar): ");
        if (senha.isEmpty()) {
            return;
        }
        try {
            AnaliseSenha analise = contexto.ferramentas().analisar(senha);
            view.relatorioAnalise(analise);
        } catch (IllegalArgumentException excecao) {
            terminal.erro(excecao.getMessage());
        }
        pausar();
    }

    private void gerar() {
        String senha = new GeradorSenhaConsole(contexto).gerarParaUso();
        if (senha != null) {
            terminal.sucesso("Senha gerada e aceita. Copie-a para o cadastro desejado.");
            pausar();
        }
    }
}

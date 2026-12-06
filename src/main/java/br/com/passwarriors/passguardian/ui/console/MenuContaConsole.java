package br.com.passwarriors.passguardian.ui.console;

import br.com.passwarriors.passguardian.model.Usuario;
import br.com.passwarriors.passguardian.security.password.AnaliseSenha;
import br.com.passwarriors.passguardian.service.ServiceException;

/**
 * Informações da conta e troca da senha mestra.
 */
public final class MenuContaConsole extends MenuBaseConsole {

    public MenuContaConsole(ContextoConsole contexto) {
        super(contexto);
    }

    public void executar() {
        while (true) {
            Usuario usuario = contexto.sessao().getUsuario();
            terminal.limparTela();
            terminal.imprimirCaixa("MINHA CONTA", java.util.List.of(
                    "Nome: " + usuario.getNome(),
                    "E-mail: " + usuario.getEmail(),
                    "Sessão: ativa e protegida",
                    "",
                    "A senha mestra protege a chave de dados (DEK).",
                    "As credenciais não são recifradas ao trocá-la."));
            terminal.linhaEmBranco();
            terminal.imprimirln(terminal.opcao(1, "Alterar senha mestra"));
            terminal.imprimirln(terminal.opcao(0, "Voltar"));
            terminal.linhaEmBranco();

            int opcao = entrada.lerOpcao(0, 1);
            if (opcao == 0) {
                return;
            }
            alterarSenha();
        }
    }

    private void alterarSenha() {
        terminal.limparTela();
        terminal.tituloSecao("ALTERAR SENHA MESTRA");
        try {
            String atual = entrada.lerSenhaObrigatoria("Senha atual: ");
            String nova = entrada.lerSenhaObrigatoria("Nova senha mestra: ");
            if (nova.length() < 8) {
                terminal.erro("A nova senha mestra deve ter pelo menos 8 caracteres.");
                pausar();
                return;
            }

            AnaliseSenha analise = contexto.ferramentas().analisar(nova);
            view.relatorioAnalise(analise);
            if (analise.isFraca()
                    && !entrada.confirmar("A nova senha mestra é fraca. Continuar mesmo assim?")) {
                return;
            }

            String confirmacao = entrada.lerSenha("Confirme a nova senha mestra: ");
            if (!nova.equals(confirmacao)) {
                terminal.erro("As senhas não coincidem.");
                pausar();
                return;
            }

            contexto.autenticacao().alterarSenha(contexto.sessao(), atual, nova);
            terminal.sucesso("Senha mestra alterada. A chave de dados foi reencapsulada.");
            pausar();
        } catch (ServiceException excecao) {
            tratar(excecao);
        }
    }
}

package br.com.passwarriors.passguardian.ui.console;

import br.com.passwarriors.passguardian.model.Cofre;
import br.com.passwarriors.passguardian.model.Credencial;
import br.com.passwarriors.passguardian.service.ServiceException;

import java.util.List;
import java.util.Map;

/**
 * Gerenciamento dos cofres do usuário autenticado.
 */
public final class MenuCofresConsole extends MenuBaseConsole {

    public MenuCofresConsole(ContextoConsole contexto) {
        super(contexto);
    }

    public void executar() {
        while (true) {
            List<Cofre> cofres;
            List<Credencial> credenciais;
            try {
                cofres = contexto.cofres().listar(contexto.sessao());
                credenciais = contexto.credenciais().listarPorUsuario(contexto.sessao());
            } catch (ServiceException excecao) {
                tratar(excecao);
                return;
            }

            Map<Long, Integer> contagens = view.contarPorCofre(credenciais);
            terminal.limparTela();
            view.listaCofres(cofres, contagens);
            imprimirAcoes(cofres.size());

            int opcao = entrada.lerOpcao(0, 4);
            switch (opcao) {
                case 0 -> {
                    return;
                }
                case 1 -> new MenuCredenciaisConsole(contexto, null, null).executar();
                case 2 -> abrirCofre(cofres);
                case 3 -> criar();
                case 4 -> gerenciar(cofres);
                default -> {
                    // Inalcançável com a validação de faixa.
                }
            }
        }
    }

    private void imprimirAcoes(int quantidade) {
        terminal.linhaEmBranco();
        if (quantidade == 0) {
            terminal.info("Nenhum cofre cadastrado. Crie um para guardar credenciais.");
        }
        terminal.imprimirln(terminal.opcao(1, "Abrir todas as credenciais"));
        if (quantidade > 0) {
            terminal.imprimirln(terminal.opcao(2, "Abrir um cofre específico"));
        }
        terminal.imprimirln(terminal.opcao(3, "Criar novo cofre"));
        if (quantidade > 0) {
            terminal.imprimirln(terminal.opcao(4, "Renomear ou excluir cofre"));
        }
        terminal.imprimirln(terminal.opcao(0, "Voltar"));
        terminal.linhaEmBranco();
    }

    private void abrirCofre(List<Cofre> cofres) {
        Cofre cofre = escolher(cofres, "ABRIR COFRE");
        if (cofre != null) {
            new MenuCredenciaisConsole(contexto, null, cofre.getId()).executar();
        }
    }

    private void criar() {
        terminal.limparTela();
        terminal.tituloSecao("NOVO COFRE");
        try {
            String nome = entrada.lerLinhaObrigatoria("Nome do cofre: ", "nome");
            contexto.cofres().criar(contexto.sessao(), nome);
            terminal.sucesso("Cofre criado!");
        } catch (ServiceException excecao) {
            tratarSemPausar(excecao);
        }
        pausar();
    }

    private void gerenciar(List<Cofre> cofres) {
        Cofre cofre = escolher(cofres, "GERENCIAR COFRE");
        if (cofre == null) {
            return;
        }

        terminal.limparTela();
        terminal.imprimirCaixa("COFRE", List.of(
                "Nome: " + cofre.getNome(),
                "Criado em: " + terminal.formatarData(cofre.getCriadoEm())));
        terminal.linhaEmBranco();
        terminal.imprimirln(terminal.opcao(1, "Renomear"));
        terminal.imprimirln(terminal.opcao(2, "Excluir"));
        terminal.imprimirln(terminal.opcao(0, "Voltar"));
        terminal.linhaEmBranco();

        int opcao = entrada.lerOpcao(0, 2);
        if (opcao == 1) {
            renomear(cofre);
        } else if (opcao == 2) {
            excluir(cofre);
        }
    }

    private void renomear(Cofre cofre) {
        try {
            String nome = entrada.lerLinhaObrigatoria(
                    "Novo nome do cofre: ", "nome");
            contexto.cofres().renomear(contexto.sessao(), cofre.getId(), nome);
            terminal.sucesso("Cofre renomeado!");
        } catch (ServiceException excecao) {
            tratarSemPausar(excecao);
        }
        pausar();
    }

    private void excluir(Cofre cofre) {
        terminal.imprimirCaixa("ATENÇÃO", List.of(
                "Você está prestes a excluir o cofre \"" + cofre.getNome() + "\".",
                "",
                "Cofres com credenciais não podem ser excluídos.",
                "Esta ação não pode ser desfeita."));
        if (!entrada.confirmar("Deseja continuar?")) {
            return;
        }
        try {
            contexto.cofres().excluir(contexto.sessao(), cofre.getId());
            terminal.sucesso("Cofre excluído!");
        } catch (ServiceException excecao) {
            tratarSemPausar(excecao);
        }
        pausar();
    }

    private Cofre escolher(List<Cofre> cofres, String titulo) {
        if (cofres.isEmpty()) {
            terminal.atencao("Nenhum cofre cadastrado.");
            pausar();
            return null;
        }
        terminal.limparTela();
        terminal.tituloSecao(titulo);
        for (int indice = 0; indice < cofres.size(); indice++) {
            terminal.imprimirln(terminal.opcao(
                    indice + 1, cofres.get(indice).getNome()));
        }
        terminal.imprimirln(terminal.opcao(0, "Cancelar"));
        terminal.linhaEmBranco();

        int escolha = entrada.lerOpcao(0, cofres.size());
        return escolha == 0 ? null : cofres.get(escolha - 1);
    }
}

package br.com.passwarriors.passguardian.ui.console;

import br.com.passwarriors.passguardian.model.Categoria;
import br.com.passwarriors.passguardian.model.Credencial;
import br.com.passwarriors.passguardian.service.ServiceException;

import java.util.List;
import java.util.Map;

/**
 * Gerenciamento das categorias do usuário autenticado.
 */
public final class MenuCategoriasConsole extends MenuBaseConsole {

    public MenuCategoriasConsole(ContextoConsole contexto) {
        super(contexto);
    }

    public void executar() {
        while (true) {
            List<Categoria> categorias;
            List<Credencial> credenciais;
            try {
                categorias = contexto.categorias().listar(contexto.sessao());
                credenciais = contexto.credenciais().listarPorUsuario(contexto.sessao());
            } catch (ServiceException excecao) {
                tratar(excecao);
                return;
            }

            Map<Long, Integer> contagens = view.contarPorCategoria(credenciais);
            terminal.limparTela();
            view.listaCategorias(categorias, contagens);
            imprimirAcoes(categorias.size());

            int opcao = entrada.lerOpcao(0, 4);
            switch (opcao) {
                case 0 -> {
                    return;
                }
                case 1 -> new MenuCredenciaisConsole(contexto, null, null).executar();
                case 2 -> filtrar(categorias);
                case 3 -> criar();
                case 4 -> gerenciar(categorias);
                default -> {
                    // Inalcançável com a validação de faixa.
                }
            }
        }
    }

    private void imprimirAcoes(int quantidade) {
        terminal.linhaEmBranco();
        if (quantidade == 0) {
            terminal.info("Nenhuma categoria cadastrada. Crie uma para organizar o cofre.");
        }
        terminal.imprimirln(terminal.opcao(1, "Abrir todas as credenciais"));
        if (quantidade > 0) {
            terminal.imprimirln(terminal.opcao(2, "Filtrar credenciais por categoria"));
        }
        terminal.imprimirln(terminal.opcao(3, "Criar nova categoria"));
        if (quantidade > 0) {
            terminal.imprimirln(terminal.opcao(4, "Renomear ou excluir categoria"));
        }
        terminal.imprimirln(terminal.opcao(0, "Voltar"));
        terminal.linhaEmBranco();
    }

    private void filtrar(List<Categoria> categorias) {
        Categoria categoria = escolher(categorias, "FILTRAR POR CATEGORIA");
        if (categoria != null) {
            new MenuCredenciaisConsole(contexto, categoria.getId(), null).executar();
        }
    }

    private void criar() {
        terminal.limparTela();
        terminal.tituloSecao("NOVA CATEGORIA");
        try {
            String nome = entrada.lerLinhaObrigatoria("Nome da categoria: ", "nome");
            contexto.categorias().criar(contexto.sessao(), nome);
            terminal.sucesso("Categoria criada!");
        } catch (ServiceException excecao) {
            tratarSemPausar(excecao);
        }
        pausar();
    }

    private void gerenciar(List<Categoria> categorias) {
        Categoria categoria = escolher(categorias, "GERENCIAR CATEGORIA");
        if (categoria == null) {
            return;
        }

        terminal.limparTela();
        terminal.imprimirCaixa("CATEGORIA", List.of(
                "Nome: " + categoria.getNome()));
        terminal.linhaEmBranco();
        terminal.imprimirln(terminal.opcao(1, "Renomear"));
        terminal.imprimirln(terminal.opcao(2, "Excluir"));
        terminal.imprimirln(terminal.opcao(0, "Voltar"));
        terminal.linhaEmBranco();

        int opcao = entrada.lerOpcao(0, 2);
        if (opcao == 1) {
            renomear(categoria);
        } else if (opcao == 2) {
            excluir(categoria);
        }
    }

    private void renomear(Categoria categoria) {
        try {
            String nome = entrada.lerLinhaObrigatoria(
                    "Novo nome da categoria: ", "nome");
            contexto.categorias().renomear(contexto.sessao(), categoria.getId(), nome);
            terminal.sucesso("Categoria renomeada!");
        } catch (ServiceException excecao) {
            tratarSemPausar(excecao);
        }
        pausar();
    }

    private void excluir(Categoria categoria) {
        terminal.imprimirCaixa("ATENÇÃO", List.of(
                "Você está prestes a excluir a categoria \""
                        + categoria.getNome() + "\".",
                "",
                "Categorias com credenciais não podem ser excluídas.",
                "Esta ação não pode ser desfeita."));
        if (!entrada.confirmar("Deseja continuar?")) {
            return;
        }
        try {
            contexto.categorias().excluir(contexto.sessao(), categoria.getId());
            terminal.sucesso("Categoria excluída!");
        } catch (ServiceException excecao) {
            tratarSemPausar(excecao);
        }
        pausar();
    }

    private Categoria escolher(List<Categoria> categorias, String titulo) {
        if (categorias.isEmpty()) {
            terminal.atencao("Nenhuma categoria cadastrada.");
            pausar();
            return null;
        }
        terminal.limparTela();
        terminal.tituloSecao(titulo);
        for (int indice = 0; indice < categorias.size(); indice++) {
            terminal.imprimirln(terminal.opcao(
                    indice + 1, categorias.get(indice).getNome()));
        }
        terminal.imprimirln(terminal.opcao(0, "Cancelar"));
        terminal.linhaEmBranco();

        int escolha = entrada.lerOpcao(0, categorias.size());
        return escolha == 0 ? null : categorias.get(escolha - 1);
    }
}

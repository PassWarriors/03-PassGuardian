package br.com.passwarriors.passguardian.ui.console;

import br.com.passwarriors.passguardian.model.Categoria;
import br.com.passwarriors.passguardian.model.Credencial;
import br.com.passwarriors.passguardian.service.ServiceException;

import java.util.List;
import java.util.Map;

/**
 * Dashboard e navegação principal após a autenticação.
 */
public final class MenuPrincipalConsole extends MenuBaseConsole {

    public MenuPrincipalConsole(ContextoConsole contexto) {
        super(contexto);
    }

    public void executar() {
        while (true) {
            List<Credencial> todas;
            List<Categoria> categorias;
            try {
                todas = contexto.credenciais().listarPorUsuario(contexto.sessao());
                categorias = contexto.categorias().listar(contexto.sessao());
            } catch (ServiceException excecao) {
                tratar(excecao);
                return;
            }

            terminal.limparTela();
            view.dashboard(contexto.sessao().getUsuario(), todas, categorias);
            imprimirAcoes();
            int opcao = entrada.lerOpcao(0, 9);

            switch (opcao) {
                case 0 -> {
                    if (entrada.confirmar("Encerrar a sessão e voltar à tela inicial?")) {
                        return;
                    }
                }
                case 1 -> new MenuCredenciaisConsole(contexto, null, null).executar();
                case 2 -> filtrarPorCategoria(categorias);
                case 3 -> new FormularioCredencialConsole(contexto).criar();
                case 4 -> new MenuFerramentasConsole(contexto).executar();
                case 5 -> new MenuCofresConsole(contexto).executar();
                case 6 -> new MenuCategoriasConsole(contexto).executar();
                case 7 -> new MenuContaConsole(contexto).executar();
                case 8 -> {
                    view.sobre();
                    pausar();
                }
                case 9 -> abrirRecente(todas);
                default -> {
                    // Inalcançável com a validação de faixa.
                }
            }
        }
    }

    private void imprimirAcoes() {
        terminal.linhaEmBranco();
        terminal.imprimirln(terminal.opcao(1, "Abrir cofre de senhas (todas)"));
        terminal.imprimirln(terminal.opcao(2, "Filtrar por categoria"));
        terminal.imprimirln(terminal.opcao(3, "Adicionar nova credencial"));
        terminal.imprimirln(terminal.opcao(4, "Ferramentas de segurança"));
        terminal.imprimirln(terminal.opcao(5, "Gerenciar cofres"));
        terminal.imprimirln(terminal.opcao(6, "Gerenciar categorias"));
        terminal.imprimirln(terminal.opcao(7, "Minha conta"));
        terminal.imprimirln(terminal.opcao(8, "Sobre"));
        terminal.imprimirln(terminal.opcao(9, "Abrir uma credencial recente"));
        terminal.imprimirln(terminal.opcao(0, "Sair da conta"));
        terminal.linhaEmBranco();
    }

    private void abrirRecente(List<Credencial> credenciais) {
        List<Credencial> recentes = view.recentes(credenciais, 4);
        if (recentes.isEmpty()) {
            terminal.info("Nenhuma credencial cadastrada ainda.");
            pausar();
            return;
        }

        terminal.linhaEmBranco();
        for (int indice = 0; indice < recentes.size(); indice++) {
            Credencial credencial = recentes.get(indice);
            terminal.imprimirln(terminal.opcao(indice + 1,
                    credencial.getTitulo() + " (" + credencial.getLogin() + ")"));
        }
        terminal.imprimirln(terminal.opcao(0, "Cancelar"));
        terminal.linhaEmBranco();

        int escolha = entrada.lerOpcao(0, recentes.size());
        if (escolha > 0) {
            new MenuCredenciaisConsole(contexto, null, null)
                    .abrir(recentes.get(escolha - 1).getId());
        }
    }

    private void filtrarPorCategoria(List<Categoria> categorias) {
        if (categorias.isEmpty()) {
            terminal.atencao("Nenhuma categoria cadastrada. Crie uma no menu de categorias.");
            pausar();
            return;
        }

        terminal.limparTela();
        terminal.tituloSecao("FILTRAR POR CATEGORIA");
        Map<Long, Integer> contagens;
        try {
            contagens = view.contarPorCategoria(
                    contexto.credenciais().listarPorUsuario(contexto.sessao()));
        } catch (ServiceException excecao) {
            tratar(excecao);
            return;
        }

        terminal.imprimirln(terminal.opcao(0, "Todas"));
        for (int indice = 0; indice < categorias.size(); indice++) {
            Categoria categoria = categorias.get(indice);
            int quantidade = contagens.getOrDefault(categoria.getId(), 0);
            terminal.imprimirln(terminal.opcao(indice + 1,
                    categoria.getNome() + " (" + quantidade + ")"));
        }
        terminal.linhaEmBranco();

        int escolha = entrada.lerOpcao(0, categorias.size());
        Long categoriaId = escolha == 0 ? null : categorias.get(escolha - 1).getId();
        new MenuCredenciaisConsole(contexto, categoriaId, null).executar();
    }
}

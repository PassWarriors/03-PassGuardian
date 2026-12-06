package br.com.passwarriors.passguardian.ui.console;

import br.com.passwarriors.passguardian.integration.hibp.ResultadoHibp;
import br.com.passwarriors.passguardian.model.Categoria;
import br.com.passwarriors.passguardian.model.Cofre;
import br.com.passwarriors.passguardian.model.Credencial;
import br.com.passwarriors.passguardian.service.ServiceException;
import br.com.passwarriors.passguardian.util.CredencialFiltro;

import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Listagem, busca, filtros, detalhes e operações individuais das credenciais.
 */
public final class MenuCredenciaisConsole extends MenuBaseConsole {

    private static final int TAMANHO_PAGINA = 8;
    private static final Set<String> COMANDOS = Set.of(
            "p", "n", "b", "f", "c", "l", "a", "0");

    private String termoBusca;
    private Long categoriaId;
    private Long cofreId;
    private int pagina;

    public MenuCredenciaisConsole(ContextoConsole contexto,
                                 Long categoriaInicial,
                                 Long cofreInicial) {
        super(contexto);
        this.categoriaId = categoriaInicial;
        this.cofreId = cofreInicial;
    }

    public void executar() {
        while (true) {
            List<Credencial> todas;
            List<Categoria> categorias;
            List<Cofre> cofres;
            try {
                todas = contexto.credenciais().listarPorUsuario(contexto.sessao());
                categorias = contexto.categorias().listar(contexto.sessao());
                cofres = contexto.cofres().listar(contexto.sessao());
            } catch (ServiceException excecao) {
                tratar(excecao);
                return;
            }

            List<Credencial> filtradas = CredencialFiltro.filtrar(
                    todas, termoBusca, categoriaId, cofreId);
            int totalPaginas = Math.max(1,
                    (filtradas.size() + TAMANHO_PAGINA - 1) / TAMANHO_PAGINA);
            pagina = Math.max(0, Math.min(pagina, totalPaginas - 1));
            int inicio = pagina * TAMANHO_PAGINA;
            int fim = Math.min(inicio + TAMANHO_PAGINA, filtradas.size());
            List<Credencial> paginaAtual = inicio >= fim
                    ? List.of()
                    : filtradas.subList(inicio, fim);

            terminal.limparTela();
            view.listaCredenciais(paginaAtual, filtradas.size(), pagina + 1,
                    totalPaginas, termoBusca, categoriaId, cofreId, categorias, cofres);
            imprimirAcoes(paginaAtual.size(), pagina, totalPaginas);

            String comando = lerComando(paginaAtual.size());
            if ("0".equals(comando)) {
                return;
            }

            switch (comando) {
                case "b" -> {
                    String novoTermo = entrada.lerLinha("Buscar por título, login, URL, categoria ou cofre: ");
                    termoBusca = novoTermo == null || novoTermo.isBlank() ? null : novoTermo.strip();
                    pagina = 0;
                }
                case "f" -> escolherCategoria(categorias);
                case "c" -> escolherCofre(cofres);
                case "l" -> {
                    termoBusca = null;
                    categoriaId = null;
                    cofreId = null;
                    pagina = 0;
                    terminal.info("Filtros removidos.");
                    pausar();
                }
                case "a" -> {
                    new FormularioCredencialConsole(contexto).criar();
                    pagina = 0;
                }
                case "p" -> pagina = Math.max(0, pagina - 1);
                case "n" -> pagina = Math.min(totalPaginas - 1, pagina + 1);
                default -> abrirCredencial(paginaAtual.get(Integer.parseInt(comando) - 1).getId());
            }
        }
    }

    /**
     * Abre diretamente o submenu de uma credencial específica.
     */
    public void abrir(long credencialId) {
        abrirCredencial(credencialId);
    }

    private void imprimirAcoes(int quantidade, int paginaAtual, int totalPaginas) {
        terminal.linhaEmBranco();
        for (int indice = 1; indice <= quantidade; indice++) {
            terminal.imprimirln(terminal.opcao(indice,
                    "Abrir credencial " + indice));
        }
        if (paginaAtual > 0) {
            terminal.imprimirln(terminal.opcao("p", "Página anterior"));
        }
        if (paginaAtual < totalPaginas - 1) {
            terminal.imprimirln(terminal.opcao("n", "Próxima página"));
        }
        terminal.imprimirln(terminal.opcao("b", "Buscar"));
        terminal.imprimirln(terminal.opcao("f", "Filtrar por categoria"));
        terminal.imprimirln(terminal.opcao("c", "Filtrar por cofre"));
        terminal.imprimirln(terminal.opcao("l", "Limpar filtros"));
        terminal.imprimirln(terminal.opcao("a", "Adicionar nova credencial"));
        terminal.imprimirln(terminal.opcao(0, "Voltar"));
        terminal.linhaEmBranco();
    }

    private String lerComando(int quantidadeItens) {
        while (true) {
            String valor = entrada.lerLinha("Opção: ").strip().toLowerCase(Locale.ROOT);
            if (valor.isEmpty()) {
                terminal.erro("Digite uma opção.");
                continue;
            }
            if (valor.chars().allMatch(Character::isDigit)) {
                try {
                    int numero = Integer.parseInt(valor);
                    if (numero == 0) {
                        return "0";
                    }
                    if (numero >= 1 && numero <= quantidadeItens) {
                        return String.valueOf(numero);
                    }
                } catch (NumberFormatException excecao) {
                    terminal.erro("Opção inválida.");
                    continue;
                }
                terminal.erro("Escolha uma credencial entre 1 e " + quantidadeItens
                        + ", ou 0 para voltar.");
                continue;
            }
            if (COMANDOS.contains(valor)) {
                return valor;
            }
            terminal.erro("Opção inválida. Use um número ou uma letra do menu.");
        }
    }

    private void abrirCredencial(long credencialId) {
        while (true) {
            Credencial credencial;
            try {
                credencial = contexto.credenciais().buscar(contexto.sessao(), credencialId);
            } catch (ServiceException excecao) {
                tratar(excecao);
                return;
            }

            terminal.limparTela();
            view.detalheCredencial(credencial, false, null);
            terminal.linhaEmBranco();
            terminal.imprimirln(terminal.opcao(1, "Revelar senha"));
            terminal.imprimirln(terminal.opcao(2, "Editar credencial"));
            terminal.imprimirln(terminal.opcao(3, "Verificar vazamentos"));
            terminal.imprimirln(terminal.opcao(4, "Excluir credencial"));
            terminal.imprimirln(terminal.opcao(0, "Voltar"));
            terminal.linhaEmBranco();

            int opcao = entrada.lerOpcao(0, 4);
            switch (opcao) {
                case 0 -> {
                    return;
                }
                case 1 -> revelarSenha(credencial);
                case 2 -> editarCredencial(credencial);
                case 3 -> verificarVazamento(credencial);
                case 4 -> {
                    if (excluirCredencial(credencial)) {
                        return;
                    }
                }
                default -> {
                    // Inalcançável com a validação de faixa.
                }
            }
        }
    }

    private void revelarSenha(Credencial credencial) {
        if (!entrada.confirmar("Revelar a senha de \"" + credencial.getTitulo() + "\"?")) {
            return;
        }
        try {
            String senha = contexto.credenciais().revelarSenha(
                    contexto.sessao(), credencial.getId());
            terminal.limparTela();
            view.detalheCredencial(credencial, true, senha);
            terminal.linhaEmBranco();
            entrada.pausar("Pressione Enter para ocultar a senha...");
            senha = null;
        } catch (ServiceException excecao) {
            tratar(excecao);
        }
    }

    private void editarCredencial(Credencial credencial) {
        Credencial atualizada = new FormularioCredencialConsole(contexto).editar(credencial);
        if (atualizada != null) {
            terminal.sucesso("Credencial atualizada!");
            pausar();
        }
    }

    private void verificarVazamento(Credencial credencial) {
        terminal.info("Consultando o Have I Been Pwned...");
        try {
            ResultadoHibp resultado = contexto.credenciais()
                    .verificarVazamento(contexto.sessao(), credencial.getId());
            view.resultadoHibp(resultado);
        } catch (ServiceException excecao) {
            tratarSemPausar(excecao);
        }
        pausar();
    }

    private boolean excluirCredencial(Credencial credencial) {
        terminal.imprimirCaixa("ATENÇÃO", List.of(
                "Você está prestes a excluir a credencial \""
                        + credencial.getTitulo() + "\".",
                "",
                "Esta ação não pode ser desfeita."));
        if (!entrada.confirmar("Deseja continuar?")) {
            return false;
        }

        try {
            contexto.credenciais().excluir(contexto.sessao(), credencial.getId());
            terminal.sucesso("Credencial excluída!");
            pausar();
            return true;
        } catch (ServiceException excecao) {
            tratar(excecao);
            return false;
        }
    }

    private void escolherCategoria(List<Categoria> categorias) {
        if (categorias.isEmpty()) {
            terminal.atencao("Nenhuma categoria cadastrada.");
            pausar();
            return;
        }
        terminal.limparTela();
        terminal.tituloSecao("FILTRAR POR CATEGORIA");
        terminal.imprimirln(terminal.opcao(0, "Todas"));
        for (int indice = 0; indice < categorias.size(); indice++) {
            terminal.imprimirln(terminal.opcao(indice + 1, categorias.get(indice).getNome()));
        }
        terminal.linhaEmBranco();
        int escolha = entrada.lerOpcao(0, categorias.size());
        categoriaId = escolha == 0 ? null : categorias.get(escolha - 1).getId();
        pagina = 0;
    }

    private void escolherCofre(List<Cofre> cofres) {
        if (cofres.isEmpty()) {
            terminal.atencao("Nenhum cofre cadastrado.");
            pausar();
            return;
        }
        terminal.limparTela();
        terminal.tituloSecao("FILTRAR POR COFRE");
        terminal.imprimirln(terminal.opcao(0, "Todos"));
        for (int indice = 0; indice < cofres.size(); indice++) {
            terminal.imprimirln(terminal.opcao(indice + 1, cofres.get(indice).getNome()));
        }
        terminal.linhaEmBranco();
        int escolha = entrada.lerOpcao(0, cofres.size());
        cofreId = escolha == 0 ? null : cofres.get(escolha - 1).getId();
        pagina = 0;
    }
}

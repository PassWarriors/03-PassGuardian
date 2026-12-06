package br.com.passwarriors.passguardian.ui.console;

import br.com.passwarriors.passguardian.model.Categoria;
import br.com.passwarriors.passguardian.model.Cofre;
import br.com.passwarriors.passguardian.model.Credencial;
import br.com.passwarriors.passguardian.security.password.AnaliseSenha;
import br.com.passwarriors.passguardian.service.ServiceException;

import java.util.List;

/**
 * Formulário de criação e edição de credenciais.
 *
 * <p>Na edição, deixar a senha em branco preserva a senha atual sem
 * descriptografá-la. A cifragem e a validação final permanecem no Service.</p>
 */
public final class FormularioCredencialConsole extends MenuBaseConsole {

    public FormularioCredencialConsole(ContextoConsole contexto) {
        super(contexto);
    }

    public Credencial criar() {
        terminal.limparTela();
        terminal.tituloSecao("NOVA CREDENCIAL");

        List<Cofre> cofres = carregarCofres();
        if (cofres == null || cofres.isEmpty()) {
            return null;
        }
        List<Categoria> categorias = carregarCategorias();

        try {
            String titulo = entrada.lerLinhaObrigatoria("Serviço: ", "serviço");
            String login = entrada.lerLinhaObrigatoria(
                    "Domínio, e-mail ou usuário: ", "login");
            Long categoriaId = selecionarCategoria(categorias, null, false);
            Long cofreId = selecionarCofre(cofres, null, false);
            if (cofreId == null) {
                terminal.info("Cadastro cancelado.");
                return null;
            }

            String senha = lerNovaSenha();
            if (senha == null) {
                terminal.info("Cadastro cancelado.");
                return null;
            }

            String url = textoOpcional("URL (opcional): ");
            String observacoes = textoOpcional("Observações (opcional): ");

            if (!confirmarResumo("CONFIRMAR NOVA CREDENCIAL",
                    titulo, login, categoriaId, cofreId, categorias, cofres, true)) {
                terminal.info("Cadastro cancelado.");
                return null;
            }

            Credencial credencial = contexto.credenciais().criar(
                    contexto.sessao(), cofreId, categoriaId,
                    titulo, login, senha, url, observacoes);
            terminal.sucesso("Credencial cadastrada!");
            pausar();
            return credencial;
        } catch (ServiceException excecao) {
            tratar(excecao);
            return null;
        }
    }

    public Credencial editar(Credencial existente) {
        if (existente == null || existente.getId() == null) {
            terminal.erro("Credencial inválida para edição.");
            pausar();
            return null;
        }

        terminal.limparTela();
        terminal.tituloSecao("EDITAR CREDENCIAL");
        List<Cofre> cofres = carregarCofres();
        if (cofres == null || cofres.isEmpty()) {
            return null;
        }
        List<Categoria> categorias = carregarCategorias();

        try {
            String titulo = lerComPadrao("Serviço", existente.getTitulo());
            String login = lerComPadrao(
                    "Domínio, e-mail ou usuário", existente.getLogin());
            Long categoriaId = selecionarCategoria(
                    categorias,
                    existente.getCategoria() == null ? null : existente.getCategoria().getId(),
                    true);
            Long cofreId = selecionarCofre(
                    cofres,
                    existente.getCofre() == null ? null : existente.getCofre().getId(),
                    true);
            if (cofreId == null) {
                terminal.info("Edição cancelada.");
                return null;
            }

            String novaSenha = lerSenhaEdicao();
            String url = lerOpcionalEditavel("URL", existente.getUrl());
            String observacoes = lerOpcionalEditavel(
                    "Observações", existente.getObservacoes());

            if (!confirmarResumo("CONFIRMAR ALTERAÇÕES",
                    titulo, login, categoriaId, cofreId, categorias, cofres,
                    novaSenha != null)) {
                terminal.info("Edição cancelada.");
                return null;
            }

            Credencial atualizada = contexto.credenciais().atualizar(
                    contexto.sessao(), existente.getId(), cofreId, categoriaId,
                    titulo, login, novaSenha, url, observacoes);
            return atualizada;
        } catch (ServiceException excecao) {
            tratar(excecao);
            return null;
        }
    }

    private String lerNovaSenha() {
        if (entrada.confirmar("Deseja gerar uma senha automaticamente?")) {
            String gerada = new GeradorSenhaConsole(contexto).gerarParaUso();
            if (gerada != null) {
                return gerada;
            }
            terminal.info("Geração cancelada; informe a senha manualmente.");
        }

        while (true) {
            String senha = entrada.lerSenha("Senha: ");
            if (senha.isEmpty()) {
                terminal.erro("A senha da credencial é obrigatória.");
                continue;
            }

            AnaliseSenha analise = contexto.ferramentas().analisar(senha);
            view.relatorioAnalise(analise);
            if (analise.isFraca()
                    && !entrada.confirmar("A senha é fraca. Deseja usá-la mesmo assim?")) {
                continue;
            }

            String confirmacao = entrada.lerSenha("Confirme a senha: ");
            if (!senha.equals(confirmacao)) {
                terminal.erro("As senhas não coincidem. Tente novamente.");
                continue;
            }
            return senha;
        }
    }

    private String lerSenhaEdicao() {
        if (entrada.confirmar("Deseja gerar uma nova senha automaticamente?")) {
            String gerada = new GeradorSenhaConsole(contexto).gerarParaUso();
            if (gerada != null) {
                return gerada;
            }
            terminal.info("Geração cancelada; a senha atual será mantida.");
            return null;
        }

        while (true) {
            String senha = entrada.lerSenha("Nova senha (Enter mantém a atual): ");
            if (senha.isEmpty()) {
                return null;
            }

            AnaliseSenha analise = contexto.ferramentas().analisar(senha);
            view.relatorioAnalise(analise);
            if (analise.isFraca()
                    && !entrada.confirmar("A senha é fraca. Deseja usá-la mesmo assim?")) {
                continue;
            }

            String confirmacao = entrada.lerSenha("Confirme a nova senha: ");
            if (!senha.equals(confirmacao)) {
                terminal.erro("As senhas não coincidem. Tente novamente.");
                continue;
            }
            return senha;
        }
    }

    private List<Cofre> carregarCofres() {
        try {
            List<Cofre> cofres = contexto.cofres().listar(contexto.sessao());
            if (!cofres.isEmpty()) {
                return cofres;
            }
            terminal.atencao("Nenhum cofre cadastrado.");
            if (!entrada.confirmar("Criar o cofre \"Pessoal\" agora?")) {
                return List.of();
            }
            contexto.cofres().criar(contexto.sessao(), "Pessoal");
            return contexto.cofres().listar(contexto.sessao());
        } catch (ServiceException excecao) {
            tratar(excecao);
            return null;
        }
    }

    private List<Categoria> carregarCategorias() {
        try {
            return contexto.categorias().listar(contexto.sessao());
        } catch (ServiceException excecao) {
            tratar(excecao);
            return List.of();
        }
    }

    private Long selecionarCategoria(List<Categoria> categorias,
                                     Long categoriaAtual,
                                     boolean editando) {
        if (editando) {
            String atual = categorias.stream()
                    .filter(categoria -> categoria.getId().equals(categoriaAtual))
                    .map(Categoria::getNome)
                    .findFirst()
                    .orElse("Sem categoria");
            terminal.imprimirln("Categoria atual: " + atual);
            if (!entrada.confirmar("Deseja alterar a categoria?")) {
                return categoriaAtual;
            }
        }

        if (categorias.isEmpty()) {
            terminal.info("Nenhuma categoria cadastrada. A credencial ficará sem categoria.");
            return null;
        }

        terminal.linhaEmBranco();
        terminal.imprimirln(terminal.opcao(0, "Sem categoria"));
        for (int indice = 0; indice < categorias.size(); indice++) {
            terminal.imprimirln(terminal.opcao(indice + 1, categorias.get(indice).getNome()));
        }
        terminal.linhaEmBranco();
        int escolha = entrada.lerOpcao(0, categorias.size());
        return escolha == 0 ? null : categorias.get(escolha - 1).getId();
    }

    private Long selecionarCofre(List<Cofre> cofres, Long cofreAtual, boolean editando) {
        if (cofres.isEmpty()) {
            terminal.erro("É necessário um cofre para guardar a credencial.");
            pausar();
            return null;
        }

        if (editando) {
            String atual = cofres.stream()
                    .filter(cofre -> cofre.getId().equals(cofreAtual))
                    .map(Cofre::getNome)
                    .findFirst()
                    .orElse(terminal.traco());
            terminal.imprimirln("Cofre atual: " + atual);
        }

        terminal.linhaEmBranco();
        for (int indice = 0; indice < cofres.size(); indice++) {
            terminal.imprimirln(terminal.opcao(indice + 1, cofres.get(indice).getNome()));
        }
        terminal.imprimirln(terminal.opcao(0, "Cancelar"));
        terminal.linhaEmBranco();
        int escolha = entrada.lerOpcao(0, cofres.size());
        return escolha == 0 ? null : cofres.get(escolha - 1).getId();
    }

    private String lerComPadrao(String rotulo, String padrao) {
        String valor = entrada.lerLinha(rotulo + " [" + padrao + "]: ").strip();
        return valor.isEmpty() ? padrao : valor;
    }

    private String lerOpcionalEditavel(String rotulo, String atual) {
        String exibicao = atual == null || atual.isBlank() ? terminal.traco() : atual;
        String valor = entrada.lerLinha(
                rotulo + " [" + exibicao + "] (Enter mantém, '-' remove): ").strip();
        if (valor.isEmpty()) {
            return atual;
        }
        if ("-".equals(valor)) {
            return null;
        }
        return valor;
    }

    private String textoOpcional(String rotulo) {
        String valor = entrada.lerLinha(rotulo).strip();
        return valor.isEmpty() ? null : valor;
    }

    private boolean confirmarResumo(String tituloCaixa,
                                    String titulo,
                                    String login,
                                    Long categoriaId,
                                    Long cofreId,
                                    List<Categoria> categorias,
                                    List<Cofre> cofres,
                                    boolean senhaNova) {
        terminal.limparTela();
        terminal.imprimirCaixa(tituloCaixa, List.of(
                "Serviço: " + titulo,
                "Usuário: " + login,
                "Categoria: " + nomeCategoria(categorias, categoriaId),
                "Cofre: " + nomeCofre(cofres, cofreId),
                "Senha: " + (senhaNova ? "nova senha informada (oculta)" : "mantida")));
        terminal.linhaEmBranco();
        return entrada.confirmar("Confirmar e salvar?");
    }

    private static String nomeCategoria(List<Categoria> categorias, Long id) {
        if (id == null) {
            return "Sem categoria";
        }
        return categorias.stream()
                .filter(categoria -> id.equals(categoria.getId()))
                .map(Categoria::getNome)
                .findFirst()
                .orElse("Categoria removida");
    }

    private static String nomeCofre(List<Cofre> cofres, Long id) {
        if (id == null) {
            return "Sem cofre";
        }
        return cofres.stream()
                .filter(cofre -> id.equals(cofre.getId()))
                .map(Cofre::getNome)
                .findFirst()
                .orElse("Cofre removido");
    }
}

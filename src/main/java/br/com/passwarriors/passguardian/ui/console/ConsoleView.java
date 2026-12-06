package br.com.passwarriors.passguardian.ui.console;

import br.com.passwarriors.passguardian.integration.hibp.ResultadoHibp;
import br.com.passwarriors.passguardian.model.Categoria;
import br.com.passwarriors.passguardian.model.Cofre;
import br.com.passwarriors.passguardian.model.Credencial;
import br.com.passwarriors.passguardian.model.Usuario;
import br.com.passwarriors.passguardian.security.password.AnaliseSenha;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Apresentação das telas do PASSGUARDIAN no terminal.
 *
 * <p>Não contém SQL, criptografia nem regras de negócio. Recebe dados já
 * consultados pelos controllers e delega a formatação visual ao
 * {@link Terminal}.</p>
 */
public final class ConsoleView {

    private final Terminal terminal;

    public ConsoleView(Terminal terminal) {
        if (terminal == null) {
            throw new IllegalArgumentException("O terminal é obrigatório.");
        }
        this.terminal = terminal;
    }

    public void bannerInicial() {
        terminal.imprimirCaixa("PASSGUARDIAN", List.of(
                "",
                terminal.centralizar("GERENCIADOR DE SENHAS", terminal.getLarguraConteudo()),
                "",
                terminal.centralizar("Suas senhas, seguras e organizadas.",
                        terminal.getLarguraConteudo()),
                ""));
        terminal.imprimirln(terminal.suave(
                "Identidade visual PASSWARRIORS - interface de terminal"));
        terminal.linhaEmBranco();
    }

    public void dashboard(Usuario usuario, List<Credencial> credenciais,
                          List<Categoria> categorias) {
        Map<Long, Integer> contagens = contarPorCategoria(credenciais);
        List<String> linhas = new ArrayList<>();

        linhas.add("Bem-vindo, " + usuario.getNome() + "!");
        linhas.add("Suas senhas, seguras e organizadas.");
        linhas.add("");
        linhas.add("TOTAL DE SENHAS: " + terminal.destaque(String.valueOf(credenciais.size())));
        linhas.add("");
        linhas.add("CATEGORIAS");
        linhas.add("  Tudo: " + credenciais.size());

        if (categorias.isEmpty()) {
            linhas.add("  Nenhuma categoria cadastrada.");
        } else {
            for (Categoria categoria : categorias) {
                int quantidade = contagens.getOrDefault(categoria.getId(), 0);
                linhas.add("  " + categoria.getNome() + ": " + quantidade);
            }
        }

        int semCategoria = contagens.getOrDefault(null, 0);
        if (semCategoria > 0) {
            linhas.add("  Sem categoria: " + semCategoria);
        }

        linhas.add("");
        linhas.add("ADICIONADOS RECENTEMENTE");

        List<Credencial> recentes = recentes(credenciais, 4);
        if (recentes.isEmpty()) {
            linhas.add("  Nenhuma credencial cadastrada ainda.");
        } else {
            int indice = 1;
            for (Credencial credencial : recentes) {
                linhas.add("[" + indice + "] " + credencial.getTitulo() + " "
                        + terminal.badgeForca(credencial.getForca(), credencial.getNivelForca()));
                linhas.add("    " + credencial.getLogin() + terminal.separadorItem()
                        + nomeCategoria(credencial));
                indice++;
            }
        }

        terminal.imprimirCaixa("DASHBOARD", linhas);
    }

    public void listaCredenciais(List<Credencial> pagina,
                                 int total,
                                 int paginaAtual,
                                 int totalPaginas,
                                 String busca,
                                 Long categoriaId,
                                 Long cofreId,
                                 List<Categoria> categorias,
                                 List<Cofre> cofres) {
        List<String> linhas = new ArrayList<>();
        linhas.add("Busca: " + (busca == null || busca.isBlank() ? terminal.traco() : busca));
        linhas.add("Categoria: " + nomeCategoria(categoriaId, categorias));
        linhas.add("Cofre: " + nomeCofre(cofreId, cofres));
        linhas.add("Exibindo " + pagina.size() + " de " + total
                + " credencial(is) | pagina " + paginaAtual + "/" + totalPaginas);
        linhas.add("");

        if (pagina.isEmpty()) {
            linhas.add("Nenhuma credencial encontrada com os filtros atuais.");
        } else {
            int numero = 1;
            for (Credencial credencial : pagina) {
                linhas.add("[" + numero + "] " + credencial.getTitulo() + " "
                        + terminal.badgeForca(credencial.getForca(), credencial.getNivelForca()));
                linhas.add("    " + credencial.getLogin());
                linhas.add("    " + nomeCategoria(credencial) + terminal.separadorItem()
                        + nomeCofre(credencial));
                linhas.add("");
                numero++;
            }
            if (!linhas.isEmpty() && linhas.get(linhas.size() - 1).isEmpty()) {
                linhas.remove(linhas.size() - 1);
            }
        }

        terminal.imprimirCaixa("COFRE DE SENHAS", linhas);
    }

    public void detalheCredencial(Credencial credencial, boolean senhaVisivel, String senha) {
        List<String> linhas = new ArrayList<>();
        linhas.add("Serviço: " + credencial.getTitulo());
        linhas.add("Usuário: " + credencial.getLogin());
        linhas.add("Categoria: " + nomeCategoria(credencial));
        linhas.add("Cofre: " + nomeCofre(credencial));
        linhas.add("Força: " + terminal.badgeForca(
                credencial.getForca(), credencial.getNivelForca()));
        linhas.add("Senha: " + (senhaVisivel && senha != null
                ? terminal.destaque(senha)
                : terminal.mascararSenha()));
        linhas.add("URL: " + valorOuTraco(credencial.getUrl()));
        linhas.add("Observações: " + valorOuTraco(credencial.getObservacoes()));
        linhas.add("Criada em: " + terminal.formatarData(credencial.getCriadoEm()));
        linhas.add("Atualizada em: " + terminal.formatarData(credencial.getAtualizadoEm()));
        terminal.imprimirCaixa("DETALHES DA CREDENCIAL", linhas);
    }

    public void relatorioAnalise(AnaliseSenha analise) {
        List<String> linhas = new ArrayList<>();
        linhas.add("Classificação: " + terminal.badgeForca(
                analise.pontuacao(), analise.classificacao().getRotulo()));
        linhas.add("Pontuação: " + analise.pontuacao() + "/100");
        linhas.add("Comprimento: " + analise.comprimento() + " caracteres");
        linhas.add("Grupos de caracteres: " + analise.gruposCaracteres() + "/4");
        linhas.add("");
        linhas.add("PROBLEMAS");
        if (analise.problemas().isEmpty()) {
            linhas.add("- Nenhum padrão previsível identificado.");
        } else {
            for (String problema : analise.problemas()) {
                linhas.add("- " + problema);
            }
        }
        linhas.add("");
        linhas.add("RECOMENDAÇÕES");
        if (analise.recomendacoes().isEmpty()) {
            linhas.add("- Nenhuma recomendação adicional.");
        } else {
            for (String recomendacao : analise.recomendacoes()) {
                linhas.add("- " + recomendacao);
            }
        }
        terminal.imprimirCaixa("ANÁLISE DE SENHA", linhas);
    }

    public void resultadoHibp(ResultadoHibp resultado) {
        switch (resultado.status()) {
            case VAZADA -> terminal.imprimirCaixa("AVISO DE SEGURANÇA", List.of(
                    "A senha foi encontrada na base Have I Been Pwned.",
                    "",
                    "Ocorrências identificadas: " + resultado.ocorrencias(),
                    "",
                    "Recomendação: substitua essa senha por uma senha exclusiva."));
            case NAO_VAZADA -> terminal.imprimirCaixa("RESULTADO DA VERIFICAÇÃO", List.of(
                    "Não foram encontradas ocorrências correspondentes",
                    "na base consultada.",
                    "",
                    "Isso não garante que a senha seja completamente segura."));
            case INDISPONIVEL -> terminal.imprimirCaixa("VERIFICAÇÃO INDISPONÍVEL", List.of(
                    "Não foi possível concluir a verificação agora.",
                    "",
                    "Nenhuma conclusão de segurança foi emitida.",
                    "Tente novamente mais tarde."));
            default -> terminal.atencao("Resultado de verificação desconhecido.");
        }
    }

    public void listaCofres(List<Cofre> cofres, Map<Long, Integer> contagens) {
        List<String> linhas = new ArrayList<>();
        if (cofres.isEmpty()) {
            linhas.add("Nenhum cofre cadastrado.");
        } else {
            int numero = 1;
            for (Cofre cofre : cofres) {
                int quantidade = contagens.getOrDefault(cofre.getId(), 0);
                linhas.add("[" + numero + "] " + cofre.getNome()
                        + " | " + quantidade + " credencial(is)");
                numero++;
            }
        }
        terminal.imprimirCaixa("COFRES", linhas);
    }

    public void listaCategorias(List<Categoria> categorias, Map<Long, Integer> contagens) {
        List<String> linhas = new ArrayList<>();
        if (categorias.isEmpty()) {
            linhas.add("Nenhuma categoria cadastrada.");
        } else {
            int numero = 1;
            for (Categoria categoria : categorias) {
                int quantidade = contagens.getOrDefault(categoria.getId(), 0);
                linhas.add("[" + numero + "] " + categoria.getNome()
                        + " | " + quantidade + " credencial(is)");
                numero++;
            }
        }
        terminal.imprimirCaixa("CATEGORIAS", linhas);
    }

    public void sobre() {
        terminal.imprimirCaixa("SOBRE O PASSGUARDIAN", List.of(
                "PASSGUARDIAN 0.2.0",
                "Gerenciador de senhas em Java 17, JDBC e MySQL 8.",
                "",
                "Autenticação com Argon2id.",
                "Credenciais protegidas com AES-256-GCM e hierarquia KEK/DEK.",
                "Verificação de vazamentos com Have I Been Pwned e k-Anonymity.",
                "",
                "Projeto acadêmico da startup fictícia PASSWARRIORS."));
    }

    public void ajuda() {
        terminal.imprimirCaixa("PASSGUARDIAN - AJUDA", List.of(
                "Uso: mvn exec:java [-Dexec.args=\"--no-color\"]",
                "Ou:  java -cp <classpath> br.com.passwarriors.passguardian.PassGuardianApplication",
                "",
                "Opções:",
                "  --no-color   desativa as cores ANSI",
                "  --ascii      usa molduras ASCII em vez de Unicode",
                "  --width=N    define a largura das molduras (50 a 110)",
                "",
                "Variáveis de banco:",
                "  PASSGUARDIAN_DB_URL",
                "  PASSGUARDIAN_DB_USER",
                "  PASSGUARDIAN_DB_PASSWORD",
                "",
                "A senha mestra é lida com Console.readPassword quando disponível."));
    }

    public void falhaInicial(String mensagem) {
        terminal.imprimirCaixa("PASSGUARDIAN - FALHA NA INICIALIZAÇÃO",
                terminal.quebrar(mensagem, terminal.getLarguraConteudo()));
    }

    public void despedida() {
        terminal.linhaEmBranco();
        terminal.imprimirln(terminal.titulo("Até logo. Suas senhas continuam protegidas."));
    }

    public Map<Long, Integer> contarPorCategoria(List<Credencial> credenciais) {
        Map<Long, Integer> contagens = new HashMap<>();
        for (Credencial credencial : credenciais) {
            Long categoriaId = credencial.getCategoria() == null
                    ? null
                    : credencial.getCategoria().getId();
            contagens.merge(categoriaId, 1, Integer::sum);
        }
        return contagens;
    }

    public Map<Long, Integer> contarPorCofre(List<Credencial> credenciais) {
        Map<Long, Integer> contagens = new LinkedHashMap<>();
        for (Credencial credencial : credenciais) {
            Long cofreId = credencial.getCofre() == null ? null : credencial.getCofre().getId();
            if (cofreId != null) {
                contagens.merge(cofreId, 1, Integer::sum);
            }
        }
        return contagens;
    }

    public List<Credencial> recentes(List<Credencial> credenciais, int limite) {
        return credenciais.stream()
                .sorted(Comparator.comparing(this::dataReferencia,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(limite)
                .toList();
    }

    public String nomeCategoria(Credencial credencial) {
        return credencial.getCategoria() == null
                ? "Sem categoria"
                : credencial.getCategoria().getNome();
    }

    public String nomeCofre(Credencial credencial) {
        return credencial.getCofre() == null ? "Sem cofre" : credencial.getCofre().getNome();
    }

    public String nomeCategoria(Long id, List<Categoria> categorias) {
        if (id == null) {
            return "Todas";
        }
        return categorias.stream()
                .filter(categoria -> id.equals(categoria.getId()))
                .map(Categoria::getNome)
                .findFirst()
                .orElse("Categoria removida");
    }

    public String nomeCofre(Long id, List<Cofre> cofres) {
        if (id == null) {
            return "Todos";
        }
        return cofres.stream()
                .filter(cofre -> id.equals(cofre.getId()))
                .map(Cofre::getNome)
                .findFirst()
                .orElse("Cofre removido");
    }

    private LocalDateTime dataReferencia(Credencial credencial) {
        return credencial.getAtualizadoEm() != null
                ? credencial.getAtualizadoEm()
                : credencial.getCriadoEm();
    }

    private String valorOuTraco(String valor) {
        return valor == null || valor.isBlank() ? terminal.traco() : valor;
    }

    /**
     * Normaliza apenas para exibição de filtros, sem alterar dados.
     */
    public static String normalizarFiltro(String valor) {
        return valor == null ? "" : valor.strip().toLowerCase(Locale.ROOT);
    }
}

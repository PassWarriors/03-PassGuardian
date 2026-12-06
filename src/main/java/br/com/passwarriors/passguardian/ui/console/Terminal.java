package br.com.passwarriors.passguardian.ui.console;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Utilitário central de apresentação no terminal.
 *
 * <p>Concentra cores ANSI de 24 bits, molduras Unicode (com alternativa
 * ASCII), títulos, separadores, mascaramento e mensagens padronizadas. A
 * identidade visual usa a paleta PASSWARRIORS.</p>
 *
 * <p>O terminal pode ser executado com {@code --no-color} ou com a variável
 * {@code NO_COLOR}; nesse caso, nenhum código ANSI é emitido. A opção
 * {@code --ascii} troca as molduras Unicode por caracteres simples.</p>
 */
public final class Terminal {

    private static final Pattern ANSI = Pattern.compile("\u001B\\[[;\\d]*m");
    private static final DateTimeFormatter DATA_HORA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private static final int LARGURA_PADRAO = 78;
    private static final int LARGURA_MINIMA = 50;
    private static final int LARGURA_MAXIMA = 110;

    private final boolean cores;
    private final boolean unicode;
    private final int largura;
    private final int larguraConteudo;

    public Terminal(boolean cores, boolean unicode, int largura) {
        this.cores = cores;
        this.unicode = unicode;
        this.largura = Math.max(LARGURA_MINIMA, Math.min(LARGURA_MAXIMA, largura));
        this.larguraConteudo = this.largura - 4;
    }

    /**
     * Cria o terminal a partir dos argumentos e do ambiente.
     *
     * <p>Argumentos aceitos: {@code --no-color}, {@code --ascii} e
     * {@code --width=N}.</p>
     */
    public static Terminal criar(String[] argumentos) {
        boolean noColor = false;
        boolean ascii = false;
        int largura = larguraDoAmbiente();

        if (argumentos != null) {
            for (String argumento : argumentos) {
                if ("--no-color".equals(argumento)) {
                    noColor = true;
                } else if ("--ascii".equals(argumento)) {
                    ascii = true;
                } else if (argumento.startsWith("--width=")) {
                    try {
                        largura = Integer.parseInt(argumento.substring("--width=".length()));
                    } catch (NumberFormatException excecao) {
                        // Mantém a largura padrão.
                    }
                }
            }
        }

        String termo = System.getenv("TERM");
        boolean semCor = noColor
                || System.console() == null
                || System.getenv("NO_COLOR") != null
                || System.getenv("PASSGUARDIAN_NO_COLOR") != null
                || "dumb".equalsIgnoreCase(termo);
        boolean semUnicode = ascii
                || System.getenv("PASSGUARDIAN_ASCII") != null
                || !ambientePareceUtf8();

        return new Terminal(!semCor, !semUnicode, largura);
    }

    public boolean isCores() {
        return cores;
    }

    public boolean isUnicode() {
        return unicode;
    }

    public int getLargura() {
        return largura;
    }

    public int getLarguraConteudo() {
        return larguraConteudo;
    }

    public void imprimir(String texto) {
        System.out.print(texto);
        System.out.flush();
    }

    public void imprimirln(String texto) {
        System.out.println(texto);
        System.out.flush();
    }

    public void imprimirln() {
        System.out.println();
        System.out.flush();
    }

    public void limparTela() {
        // Em execução não interativa, evita sequências de controle no log.
        if (System.console() != null || "1".equals(System.getenv("PASSGUARDIAN_CLEAR"))) {
            System.out.print("\u001B[2J\u001B[H");
            System.out.flush();
        }
    }

    public void tituloSecao(String texto) {
        imprimirln();
        String tituloFormatado = "  " + texto.toUpperCase(Locale.ROOT);
        int preenchimento = Math.max(0, largura - larguraVisivel(tituloFormatado));
        imprimirln(fundo(63, 38, 77) + corTitulo() + negrito()
                + tituloFormatado + " ".repeat(preenchimento) + reset());
        imprimirln(corBorda() + repetir('─', largura, '-') + reset());
    }

    public void separador() {
        imprimirln(corBorda() + repetir('─', largura, '-') + reset());
    }

    public void linhaEmBranco() {
        imprimirln();
    }

    public String titulo(String texto) {
        return corTitulo() + negrito() + texto + reset();
    }

    public String destaque(String texto) {
        return corDestaque() + negrito() + texto + reset();
    }

    public String suave(String texto) {
        return corSuave() + texto + reset();
    }

    public void sucesso(String texto) {
        imprimirln(corSucesso() + negrito() + "[SUCESSO] " + reset() + texto);
    }

    public void atencao(String texto) {
        imprimirln(corAtencao() + negrito() + "[ATENÇÃO] " + reset() + texto);
    }

    public void erro(String texto) {
        imprimirln(corErro() + negrito() + "[ERRO] " + reset() + texto);
    }

    public void info(String texto) {
        imprimirln(corInfo() + negrito() + "[INFO] " + reset() + texto);
    }

    public String opcao(int numero, String texto) {
        return opcao(String.valueOf(numero), texto);
    }

    public String opcao(String tecla, String texto) {
        return fundo(93, 39, 71) + corDestaque() + negrito()
                + "[" + tecla + "]" + reset() + " " + texto;
    }

    public String mascararSenha() {
        return unicode ? "••••••••" : "********";
    }

    public String separadorItem() {
        return unicode ? " • " : " | ";
    }

    public String traco() {
        return unicode ? "—" : "-";
    }

    public String badgeForca(Integer forca, String nivel) {
        String rotulo = nivel == null || nivel.isBlank()
                ? "NÃO ANALISADA"
                : nivel.toUpperCase(Locale.ROOT);
        String valor = forca == null ? rotulo : rotulo + " " + forca + "/100";
        String cor = corDaForca(nivel);
        return cor + negrito() + "[" + valor + "]" + reset();
    }

    public String formatarData(LocalDateTime data) {
        return data == null ? traco() : DATA_HORA.format(data);
    }

    /**
     * Imprime uma moldura com título opcional.
     *
     * <p>As linhas recebidas podem conter ANSI; a largura visível é calculada
     * sem os códigos de controle.</p>
     */
    public void imprimirCaixa(String titulo, List<String> linhas) {
        String topo = unicode
                ? "╔" + repetir('═', largura - 2, '=') + "╗"
                : "+" + repetir('-', largura - 2, '-') + "+";
        String base = unicode
                ? "╚" + repetir('═', largura - 2, '=') + "╝"
                : "+" + repetir('-', largura - 2, '-') + "+";
        String divisoria = unicode
                ? "╠" + repetir('═', largura - 2, '=') + "╣"
                : "+" + repetir('-', largura - 2, '-') + "+";

        imprimirln(corBorda() + topo + reset());

        if (titulo != null && !titulo.isBlank()) {
            imprimirLinhaCaixa(centralizar(titulo.toUpperCase(Locale.ROOT), larguraConteudo));
            imprimirln(corBorda() + divisoria + reset());
        }

        if (linhas == null || linhas.isEmpty()) {
            imprimirLinhaCaixa("");
        } else {
            for (String linha : linhas) {
                if (linha != null && contemAnsi(linha)) {
                    imprimirLinhaCaixa(linha);
                } else {
                    for (String parte : quebrar(linha, larguraConteudo)) {
                        imprimirLinhaCaixa(parte);
                    }
                }
            }
        }

        imprimirln(corBorda() + base + reset());
    }

    public void imprimirCaixa(String titulo, String... linhas) {
        imprimirCaixa(titulo, List.of(linhas));
    }

    /**
     * Divide texto em linhas que caibam em {@code limite} colunas, sem perder
     * palavras quando possível.
     */
    public List<String> quebrar(String texto, int limite) {
        if (texto == null || texto.isEmpty()) {
            return List.of("");
        }
        int larguraUtil = Math.max(1, limite);
        List<String> resultado = new ArrayList<>();

        for (String paragrafo : texto.split("\\R", -1)) {
            if (paragrafo.isEmpty()) {
                resultado.add("");
                continue;
            }

            String restante = paragrafo;
            while (restante.length() > larguraUtil) {
                int corte = restante.lastIndexOf(' ', larguraUtil);
                if (corte <= 0) {
                    corte = larguraUtil;
                }
                resultado.add(restante.substring(0, corte).stripTrailing());
                restante = restante.substring(corte).stripLeading();
            }
            resultado.add(restante);
        }
        return resultado;
    }

    public String centralizar(String texto, int largura) {
        String visivel = texto == null ? "" : texto;
        int comprimento = larguraVisivel(visivel);
        if (comprimento >= largura) {
            return visivel;
        }
        int esquerda = (largura - comprimento) / 2;
        int direita = largura - comprimento - esquerda;
        return " ".repeat(esquerda) + visivel + " ".repeat(direita);
    }

    private void imprimirLinhaCaixa(String conteudo) {
        String linha = conteudo == null ? "" : conteudo;
        int visivel = larguraVisivel(linha);
        int preenchimento = Math.max(0, larguraConteudo - visivel);
        if (unicode) {
            imprimirln(corBorda() + "║" + reset() + " " + linha
                    + " ".repeat(preenchimento) + " " + corBorda() + "║" + reset());
        } else {
            imprimirln(corBorda() + "|" + reset() + " " + linha
                    + " ".repeat(preenchimento) + " " + corBorda() + "|" + reset());
        }
    }

    private String corDaForca(String nivel) {
        if (nivel == null) {
            return corSuave();
        }
        String normalizado = nivel.toLowerCase(Locale.ROOT);
        if (normalizado.startsWith("forte")) {
            return corSucesso();
        }
        if (normalizado.startsWith("intermedi")) {
            return corAtencao();
        }
        return corErro();
    }

    private String repetir(char unicodeChar, int quantidade, char asciiChar) {
        return String.valueOf(unicode ? unicodeChar : asciiChar).repeat(Math.max(0, quantidade));
    }

    private int larguraVisivel(String texto) {
        return ANSI.matcher(texto).replaceAll("").length();
    }

    private boolean contemAnsi(String texto) {
        return ANSI.matcher(texto).find();
    }

    private String corTitulo() {
        return cores ? rgb(251, 149, 83) : "";
    }

    private String corDestaque() {
        return cores ? rgb(219, 70, 72) : "";
    }

    private String corBorda() {
        return cores ? rgb(159, 54, 71) : "";
    }

    private String corSuave() {
        return cores ? rgb(170, 155, 180) : "";
    }

    private String corSucesso() {
        return cores ? rgb(251, 149, 83) : "";
    }

    private String corAtencao() {
        return cores ? rgb(219, 70, 72) : "";
    }

    private String corErro() {
        return cores ? rgb(219, 70, 72) : "";
    }

    private String corInfo() {
        return cores ? rgb(159, 54, 71) : "";
    }

    private String negrito() {
        return cores ? "\u001B[1m" : "";
    }

    private String reset() {
        return cores ? "\u001B[0m" : "";
    }

    private String rgb(int vermelho, int verde, int azul) {
        return "\u001B[38;2;" + vermelho + ";" + verde + ";" + azul + "m";
    }

    private String fundo(int vermelho, int verde, int azul) {
        return cores ? "\u001B[48;2;" + vermelho + ";" + verde + ";" + azul + "m" : "";
    }

    private static int larguraDoAmbiente() {
        String colunas = System.getenv("COLUMNS");
        if (colunas != null) {
            try {
                return Integer.parseInt(colunas);
            } catch (NumberFormatException excecao) {
                // Usa o padrão.
            }
        }
        return LARGURA_PADRAO;
    }

    private static boolean ambientePareceUtf8() {
        String locale = System.getenv("LC_ALL");
        if (locale == null || locale.isBlank()) {
            locale = System.getenv("LANG");
        }
        if (locale == null || locale.isBlank()) {
            return true;
        }
        String normalizado = locale.toUpperCase(Locale.ROOT);
        return normalizado.contains("UTF-8") || normalizado.contains("UTF8");
    }
}

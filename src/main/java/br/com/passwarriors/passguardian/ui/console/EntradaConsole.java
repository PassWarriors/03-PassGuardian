package br.com.passwarriors.passguardian.ui.console;

import java.io.Console;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Scanner;

/**
 * Leitura de dados do terminal.
 *
 * <p>Usa {@link Console#readPassword()} quando a JVM está conectada a um
 * terminal real. Em ambientes que não oferecem {@code Console}, a leitura
 * ocorre por {@link Scanner} e um aviso informa que os caracteres podem
 * aparecer na tela.</p>
 */
public final class EntradaConsole {

    private final Terminal terminal;
    private final Console console;
    private final Scanner scanner;
    private boolean avisoSenhaVisivelEmitido;

    public EntradaConsole(Terminal terminal) {
        if (terminal == null) {
            throw new IllegalArgumentException("O terminal é obrigatório.");
        }
        this.terminal = terminal;
        this.console = System.console();
        this.scanner = console == null
                ? new Scanner(System.in, StandardCharsets.UTF_8)
                : null;
    }

    public String lerLinha(String rotulo) {
        terminal.imprimir(rotulo);
        if (console != null) {
            String linha = console.readLine();
            if (linha == null) {
                throw new EntradaEncerradaException();
            }
            return linha;
        }

        try {
            if (!scanner.hasNextLine()) {
                throw new EntradaEncerradaException();
            }
            return scanner.nextLine();
        } catch (NoSuchElementException excecao) {
            throw new EntradaEncerradaException(excecao);
        }
    }

    public String lerLinhaObrigatoria(String rotulo, String campo) {
        while (true) {
            String valor = lerLinha(rotulo).strip();
            if (!valor.isEmpty()) {
                return valor;
            }
            terminal.erro("O campo " + campo + " é obrigatório.");
        }
    }

    public String lerSenha(String rotulo) {
        if (console == null) {
            avisarSenhaVisivel();
            return lerLinha(rotulo);
        }

        terminal.imprimir(rotulo);
        char[] caracteres = console.readPassword();
        terminal.imprimirln();
        if (caracteres == null) {
            throw new EntradaEncerradaException();
        }
        try {
            return new String(caracteres);
        } finally {
            Arrays.fill(caracteres, '\0');
        }
    }

    public String lerSenhaObrigatoria(String rotulo) {
        while (true) {
            String senha = lerSenha(rotulo);
            if (!senha.isEmpty()) {
                return senha;
            }
            terminal.erro("A senha não pode ser vazia.");
        }
    }

    public int lerInteiro(String rotulo, int minimo, int maximo) {
        while (true) {
            String valor = lerLinha(rotulo).strip();
            if (valor.isEmpty()) {
                terminal.erro("Digite uma opção numérica.");
                continue;
            }
            try {
                int numero = Integer.parseInt(valor);
                if (numero < minimo || numero > maximo) {
                    terminal.erro("Escolha uma opção entre " + minimo + " e " + maximo + ".");
                    continue;
                }
                return numero;
            } catch (NumberFormatException excecao) {
                terminal.erro("Opção inválida. Digite apenas o número.");
            }
        }
    }

    public int lerOpcao(int minimo, int maximo) {
        return lerInteiro("Opção: ", minimo, maximo);
    }

    public boolean confirmar(String pergunta) {
        String resposta = lerLinha(pergunta + " [s/N]: ").strip().toLowerCase(Locale.ROOT);
        return "s".equals(resposta) || "sim".equals(resposta)
                || "y".equals(resposta) || "yes".equals(resposta);
    }

    public void pausar() {
        lerLinha("Pressione Enter para continuar...");
    }

    public void pausar(String mensagem) {
        lerLinha(mensagem);
    }

    private void avisarSenhaVisivel() {
        if (!avisoSenhaVisivelEmitido) {
            terminal.atencao("Este terminal não oferece leitura mascarada; "
                    + "a senha digitada pode aparecer na tela.");
            avisoSenhaVisivelEmitido = true;
        }
    }
}

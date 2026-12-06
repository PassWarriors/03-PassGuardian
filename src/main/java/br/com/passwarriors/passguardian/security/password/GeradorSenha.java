package br.com.passwarriors.passguardian.security.password;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Gerador de senhas com {@link SecureRandom}.
 *
 * <p>Garante pelo menos um caractere de cada grupo selecionado e embaralha o
 * resultado com o mesmo gerador criptograficamente seguro. Não usa
 * {@code Math.random()}.</p>
 */
public final class GeradorSenha {

    static final String MAIUSCULAS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    static final String MINUSCULAS = "abcdefghijklmnopqrstuvwxyz";
    static final String NUMEROS = "0123456789";
    static final String SIMBOLOS = "!@#$%^&*()-_=+[]{};:,.?/";

    private final SecureRandom aleatorio;
    private final AnalisadorSenha analisador;

    public GeradorSenha() {
        this(new SecureRandom(), new AnalisadorSenha());
    }

    public GeradorSenha(AnalisadorSenha analisador) {
        this(new SecureRandom(), analisador);
    }

    GeradorSenha(SecureRandom aleatorio, AnalisadorSenha analisador) {
        if (aleatorio == null || analisador == null) {
            throw new IllegalArgumentException("Gerador aleatório e analisador são obrigatórios.");
        }
        this.aleatorio = aleatorio;
        this.analisador = analisador;
    }

    /**
     * Gera uma senha conforme as opções e devolve o texto e a análise.
     */
    public SenhaGerada gerar(OpcoesGeracaoSenha opcoes) {
        if (opcoes == null) {
            throw new IllegalArgumentException("As opções de geração são obrigatórias.");
        }

        SenhaGerada gerada = gerarUmaVez(opcoes);

        // Para combinações capazes de atingir a classificação Forte, tenta
        // novamente algumas vezes caso um padrão previsível tenha surgido.
        if (opcoes.comprimento() >= 16 && opcoes.quantidadeGrupos() >= 3) {
            int tentativas = 1;
            while (!gerada.analise().isForte() && tentativas < 10) {
                gerada = gerarUmaVez(opcoes);
                tentativas++;
            }
        }
        return gerada;
    }

    private SenhaGerada gerarUmaVez(OpcoesGeracaoSenha opcoes) {
        List<String> grupos = gruposSelecionados(opcoes);
        char[] caracteres = new char[opcoes.comprimento()];
        int posicao = 0;

        for (String grupo : grupos) {
            caracteres[posicao++] = grupo.charAt(aleatorio.nextInt(grupo.length()));
        }

        String todos = String.join("", grupos);
        while (posicao < caracteres.length) {
            caracteres[posicao++] = todos.charAt(aleatorio.nextInt(todos.length()));
        }

        for (int indice = caracteres.length - 1; indice > 0; indice--) {
            int destino = aleatorio.nextInt(indice + 1);
            char temporario = caracteres[indice];
            caracteres[indice] = caracteres[destino];
            caracteres[destino] = temporario;
        }

        String senha = new String(caracteres);
        Arrays.fill(caracteres, '\0');
        return new SenhaGerada(senha, analisador.analisar(senha));
    }

    private static List<String> gruposSelecionados(OpcoesGeracaoSenha opcoes) {
        List<String> grupos = new ArrayList<>(4);
        if (opcoes.maiusculas()) {
            grupos.add(MAIUSCULAS);
        }
        if (opcoes.minusculas()) {
            grupos.add(MINUSCULAS);
        }
        if (opcoes.numeros()) {
            grupos.add(NUMEROS);
        }
        if (opcoes.simbolos()) {
            grupos.add(SIMBOLOS);
        }
        return grupos;
    }
}

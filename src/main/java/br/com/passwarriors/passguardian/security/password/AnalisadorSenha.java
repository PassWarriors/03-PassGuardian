package br.com.passwarriors.passguardian.security.password;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Análise heurística de força de senhas.
 *
 * <p>O algoritmo atribui pontos por comprimento e variedade de caracteres,
 * subtrai pontos por padrões previsíveis e classifica o resultado em fraca,
 * intermediária ou forte. É uma referência de qualidade, não uma prova de
 * segurança criptográfica.</p>
 *
 * <p>A senha original não é registrada em logs nem armazenada neste objeto.</p>
 */
public final class AnalisadorSenha {

    private static final int PONTUACAO_MAXIMA = 100;

    private static final String ALFABETO = "abcdefghijklmnopqrstuvwxyz";
    private static final String NUMEROS_CRESCENTES = "0123456789";
    private static final String NUMEROS_DECRESCENTES = "9876543210";
    private static final List<String> LINHAS_TECLADO = List.of(
            "qwertyuiop", "asdfghjkl", "zxcvbnm");

    private static final Set<String> SENHAS_COMUNS = Set.of(
            "password", "password123", "password123!", "123456", "12345678",
            "123456789", "1234567890", "qwerty", "qwerty123", "admin", "admin123",
            "senha", "senha123", "senha123!", "iloveyou", "letmein", "welcome",
            "abc123", "111111", "000000");

    private static final List<String> PALAVRAS_COMUNS = List.of(
            "password", "senha", "admin", "qwerty", "welcome", "iloveyou",
            "letmein");

    private static final Pattern REPETICAO =
            Pattern.compile("(.)\\1{2,}", Pattern.DOTALL);
    private static final Pattern REPETICAO_NUMERICA =
            Pattern.compile("(\\d)\\1{2,}");
    private static final Pattern ANO =
            Pattern.compile("(?:19|20)\\d{2}");
    private static final Pattern SUFIXO_PREVISIVEL =
            Pattern.compile("(?:1234|123)[!@#$%^&*()\\-_=+\\[\\]{};:,.?/]*$");

    /**
     * Analisa uma senha sem retê-la.
     *
     * @param senha senha em claro; não pode ser nula
     * @return pontuação, classificação, problemas e recomendações
     */
    public AnaliseSenha analisar(String senha) {
        if (senha == null) {
            throw new IllegalArgumentException("A senha a analisar não pode ser nula.");
        }

        if (senha.isEmpty()) {
            return new AnaliseSenha(
                    0,
                    ClassificacaoSenha.FRACA,
                    0,
                    0,
                    true,
                    List.of("A senha está vazia."),
                    List.of("Informe uma senha com pelo menos 16 caracteres."));
        }

        String minuscula = senha.toLowerCase(Locale.ROOT);
        if (SENHAS_COMUNS.contains(minuscula)) {
            return new AnaliseSenha(
                    0,
                    ClassificacaoSenha.FRACA,
                    senha.length(),
                    contarGrupos(senha),
                    true,
                    List.of("A senha está na lista de senhas extremamente comuns."),
                    List.of("Escolha uma senha diferente e exclusiva para esta conta.",
                            "Considere gerar uma senha aleatória com o gerador do PASSGUARDIAN."));
        }

        int pontuacao = 0;
        List<String> problemas = new ArrayList<>();
        List<String> recomendacoes = new ArrayList<>();
        boolean padraoPerigoso = false;

        int comprimento = senha.length();
        if (comprimento >= 20) {
            pontuacao += 40;
        } else if (comprimento >= 16) {
            pontuacao += 30;
        } else if (comprimento >= 12) {
            pontuacao += 20;
        } else {
            problemas.add("Comprimento inferior a 12 caracteres.");
            recomendacoes.add("Use pelo menos 16 caracteres.");
        }

        int grupos = contarGrupos(senha);
        pontuacao += grupos * 10;
        if (grupos < 3) {
            problemas.add("Pouca variedade de caracteres.");
            recomendacoes.add("Combine letras maiúsculas, minúsculas, números e símbolos.");
        }

        if (possuiSequenciaPrevisivel(minuscula)) {
            pontuacao -= 20;
            padraoPerigoso = true;
            problemas.add("Sequência previsível de letras, números ou teclado.");
            recomendacoes.add("Evite sequências como abcd, 1234 ou qwerty.");
        }

        if (REPETICAO.matcher(senha).find()) {
            pontuacao -= 20;
            padraoPerigoso = true;
            problemas.add("Repetição de três ou mais caracteres iguais.");
            recomendacoes.add("Evite repetir o mesmo caractere em sequência.");
        }

        if (possuiRepeticaoOuSequenciaNumerica(senha)) {
            pontuacao -= 15;
            padraoPerigoso = true;
            problemas.add("Repetição ou sequência numérica previsível.");
            recomendacoes.add("Evite números repetidos ou em ordem crescente.");
        }

        if (possuiPalavraComum(minuscula)) {
            pontuacao -= 30;
            padraoPerigoso = true;
            problemas.add("Contém uma palavra comum em senhas.");
            recomendacoes.add("Não use palavras como password, senha, admin ou qwerty.");
        }

        if (ANO.matcher(senha).find()) {
            pontuacao -= 10;
            padraoPerigoso = true;
            problemas.add("Contém um ano no padrão 19XX ou 20XX.");
            recomendacoes.add("Evite datas e anos fáceis de descobrir.");
        }

        if (SUFIXO_PREVISIVEL.matcher(minuscula).find()) {
            pontuacao -= 20;
            padraoPerigoso = true;
            problemas.add("Termina com um sufixo numérico previsível.");
            recomendacoes.add("Evite terminar a senha com 123 ou 1234.");
        }

        if (!senha.equals(senha.strip())) {
            pontuacao -= 10;
            padraoPerigoso = true;
            problemas.add("A senha possui espaços no início ou no fim.");
            recomendacoes.add("Remova espaços nas extremidades da senha.");
        }

        pontuacao = Math.max(0, Math.min(PONTUACAO_MAXIMA, pontuacao));

        ClassificacaoSenha classificacao = classificar(
                comprimento, grupos, pontuacao, padraoPerigoso);

        if (classificacao != ClassificacaoSenha.FORTE && comprimento < 16) {
            recomendacoes.add("Aumente o comprimento para pelo menos 16 caracteres.");
        }
        if (classificacao == ClassificacaoSenha.FRACA) {
            recomendacoes.add("Considere gerar uma senha aleatória com o PASSGUARDIAN.");
        }

        return new AnaliseSenha(
                pontuacao,
                classificacao,
                comprimento,
                grupos,
                padraoPerigoso,
                removerDuplicatas(problemas),
                removerDuplicatas(recomendacoes));
    }

    private static ClassificacaoSenha classificar(int comprimento, int grupos,
                                                   int pontuacao, boolean padraoPerigoso) {
        if (comprimento >= 16 && grupos >= 3 && !padraoPerigoso && pontuacao >= 60) {
            return ClassificacaoSenha.FORTE;
        }
        if (comprimento >= 12 && !padraoPerigoso && pontuacao >= 35) {
            return ClassificacaoSenha.INTERMEDIARIA;
        }
        return ClassificacaoSenha.FRACA;
    }

    private static int contarGrupos(String senha) {
        boolean maiuscula = false;
        boolean minuscula = false;
        boolean numero = false;
        boolean simbolo = false;

        for (int indice = 0; indice < senha.length(); indice++) {
            char caractere = senha.charAt(indice);
            if (Character.isUpperCase(caractere)) {
                maiuscula = true;
            } else if (Character.isLowerCase(caractere)) {
                minuscula = true;
            } else if (Character.isDigit(caractere)) {
                numero = true;
            } else if (!Character.isWhitespace(caractere)) {
                simbolo = true;
            }
        }

        return (maiuscula ? 1 : 0) + (minuscula ? 1 : 0)
                + (numero ? 1 : 0) + (simbolo ? 1 : 0);
    }

    private static boolean possuiSequenciaPrevisivel(String minuscula) {
        return contemSequencia(minuscula, ALFABETO)
                || contemSequencia(minuscula, NUMEROS_CRESCENTES)
                || contemSequencia(minuscula, NUMEROS_DECRESCENTES)
                || LINHAS_TECLADO.stream().anyMatch(linha -> contemSequencia(minuscula, linha));
    }

    private static boolean contemSequencia(String texto, String referencia) {
        if (texto.length() < 4 || referencia.length() < 4) {
            return false;
        }
        for (int inicio = 0; inicio + 4 <= texto.length(); inicio++) {
            if (referencia.contains(texto.substring(inicio, inicio + 4))) {
                return true;
            }
        }
        return false;
    }

    private static boolean possuiRepeticaoOuSequenciaNumerica(String senha) {
        if (REPETICAO_NUMERICA.matcher(senha).find()) {
            return true;
        }
        for (int inicio = 0; inicio + 4 <= senha.length(); inicio++) {
            String trecho = senha.substring(inicio, inicio + 4);
            if (trecho.chars().allMatch(Character::isDigit)
                    && NUMEROS_CRESCENTES.contains(trecho)) {
                return true;
            }
        }
        return false;
    }

    private static boolean possuiPalavraComum(String minuscula) {
        return PALAVRAS_COMUNS.stream().anyMatch(minuscula::contains);
    }

    private static List<String> removerDuplicatas(List<String> valores) {
        return List.copyOf(new LinkedHashSet<>(valores));
    }
}

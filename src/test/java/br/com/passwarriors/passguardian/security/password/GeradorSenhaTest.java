package br.com.passwarriors.passguardian.security.password;

import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GeradorSenhaTest {

    private final GeradorSenha gerador = new GeradorSenha();

    @Test
    void respeitaComprimentoEIncluiTodosOsGrupos() {
        OpcoesGeracaoSenha opcoes = new OpcoesGeracaoSenha(20, true, true, true, true);
        String senha = gerador.gerar(opcoes).senha();

        assertEquals(20, senha.length());
        assertTrue(senha.chars().anyMatch(Character::isUpperCase));
        assertTrue(senha.chars().anyMatch(Character::isLowerCase));
        assertTrue(senha.chars().anyMatch(Character::isDigit));
        assertTrue(senha.chars().anyMatch(caractere ->
                !Character.isLetterOrDigit(caractere)));
    }

    @Test
    void incluiApenasOsGruposSelecionados() {
        OpcoesGeracaoSenha opcoes = new OpcoesGeracaoSenha(12, false, true, true, false);
        String senha = gerador.gerar(opcoes).senha();

        assertEquals(12, senha.length());
        assertTrue(senha.chars().allMatch(Character::isLowerCase)
                || senha.chars().allMatch(Character::isDigit)
                || senha.chars().allMatch(caractere ->
                        Character.isLowerCase(caractere) || Character.isDigit(caractere)));
        assertFalse(senha.chars().anyMatch(Character::isUpperCase));
        assertFalse(senha.chars().anyMatch(caractere ->
                !Character.isLetterOrDigit(caractere)));
    }

    @Test
    void comprimentoIgualAoNumeroDeGruposFunciona() {
        OpcoesGeracaoSenha opcoes = new OpcoesGeracaoSenha(4, true, true, true, true);
        String senha = gerador.gerar(opcoes).senha();

        assertEquals(4, senha.length());
        assertTrue(senha.chars().anyMatch(Character::isUpperCase));
        assertTrue(senha.chars().anyMatch(Character::isLowerCase));
        assertTrue(senha.chars().anyMatch(Character::isDigit));
        assertTrue(senha.chars().anyMatch(caractere ->
                !Character.isLetterOrDigit(caractere)));
    }

    @RepeatedTest(20)
    void geraValoresDiferentesComSecureRandom() {
        OpcoesGeracaoSenha opcoes = OpcoesGeracaoSenha.padrao();
        String primeira = gerador.gerar(opcoes).senha();
        String segunda = gerador.gerar(opcoes).senha();
        assertNotEquals(primeira, segunda);
    }

    @RepeatedTest(30)
    void senhaPadraoGeradaEhClassificadaComoForte() {
        SenhaGerada gerada = gerador.gerar(OpcoesGeracaoSenha.padrao());
        assertEquals(ClassificacaoSenha.FORTE, gerada.analise().classificacao());
    }

    @Test
    void devolveAnaliseDaSenhaGerada() {
        SenhaGerada gerada = gerador.gerar(OpcoesGeracaoSenha.padrao());

        assertEquals(gerada.senha().length(), gerada.analise().comprimento());
        assertEquals(ClassificacaoSenha.FORTE, gerada.analise().classificacao());
        assertFalse(gerada.toString().contains(gerada.senha()));
    }

    @Test
    void opcoesInvalidasSaoRejeitadas() {
        assertThrows(IllegalArgumentException.class,
                () -> new OpcoesGeracaoSenha(3, true, true, true, true));
        assertThrows(IllegalArgumentException.class,
                () -> new OpcoesGeracaoSenha(20, false, false, false, false));
        assertThrows(IllegalArgumentException.class,
                () -> new OpcoesGeracaoSenha(2, true, true, true, false));
        assertThrows(IllegalArgumentException.class,
                () -> gerador.gerar(null));
    }

    @Test
    void alfabetoSemDuplicatas() {
        Set<Character> caracteres = new HashSet<>();
        for (char caractere : (GeradorSenha.MAIUSCULAS
                + GeradorSenha.MINUSCULAS
                + GeradorSenha.NUMEROS
                + GeradorSenha.SIMBOLOS).toCharArray()) {
            assertTrue(caracteres.add(caractere),
                    () -> "Caractere duplicado no alfabeto: " + caractere);
        }
    }
}

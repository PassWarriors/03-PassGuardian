package br.com.passwarriors.passguardian.security.password;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnalisadorSenhaTest {

    private final AnalisadorSenha analisador = new AnalisadorSenha();

    @Test
    void senhaVaziaOuComumRecebeZero() {
        AnaliseSenha vazia = analisador.analisar("");
        assertEquals(0, vazia.pontuacao());
        assertEquals(ClassificacaoSenha.FRACA, vazia.classificacao());
        assertTrue(vazia.possuiPadraoPerigoso());

        AnaliseSenha comum = analisador.analisar("password123");
        assertEquals(0, comum.pontuacao());
        assertEquals(ClassificacaoSenha.FRACA, comum.classificacao());
        assertTrue(comum.problemas().stream()
                .anyMatch(problema -> problema.contains("comuns")));
    }

    @Test
    void senhaLongaComQuatroGruposSemPadroesEhForte() {
        AnaliseSenha analise = analisador.analisar("G7#vL2!qR9@xT4$w");

        assertEquals(70, analise.pontuacao());
        assertEquals(ClassificacaoSenha.FORTE, analise.classificacao());
        assertEquals(16, analise.comprimento());
        assertEquals(4, analise.gruposCaracteres());
        assertFalse(analise.possuiPadraoPerigoso());
        assertTrue(analise.problemas().isEmpty());
        assertTrue(analise.isForte());
    }

    @Test
    void senhaCurtaEhFraca() {
        AnaliseSenha analise = analisador.analisar("Ab1!xY");

        assertEquals(ClassificacaoSenha.FRACA, analise.classificacao());
        assertTrue(analise.problemas().stream()
                .anyMatch(problema -> problema.contains("Comprimento")));
        assertTrue(analise.recomendacoes().stream()
                .anyMatch(recomendacao -> recomendacao.contains("16")));
    }

    @Test
    void senhaIntermediariaNaoEhForteNemFraca() {
        AnaliseSenha analise = analisador.analisar("Xy!Zt9#Kp2@L");

        assertEquals(12, analise.comprimento());
        assertEquals(ClassificacaoSenha.INTERMEDIARIA, analise.classificacao());
        assertTrue(analise.isIntermediaria());
        assertEquals(60, analise.pontuacao());
    }

    @Test
    void identificaSequenciaRepeticaoAnoESufixo() {
        AnaliseSenha sequencia = analisador.analisar("Abcd!9876XyZ");
        assertTrue(sequencia.possuiPadraoPerigoso());
        assertTrue(sequencia.problemas().stream()
                .anyMatch(problema -> problema.contains("Sequência")));

        AnaliseSenha repeticao = analisador.analisar("Aaaa!Bbb#Cc2@Xy");
        assertTrue(repeticao.possuiPadraoPerigoso());
        assertTrue(repeticao.problemas().stream()
                .anyMatch(problema -> problema.contains("Repetição")));

        AnaliseSenha ano = analisador.analisar("Xy!Zt9#Kp2@Lm2024");
        assertTrue(ano.possuiPadraoPerigoso());
        assertTrue(ano.problemas().stream()
                .anyMatch(problema -> problema.contains("ano")));

        AnaliseSenha sufixo = analisador.analisar("Xy!Zt9#Kp2@Lm1234");
        assertTrue(sufixo.possuiPadraoPerigoso());
        assertTrue(sufixo.problemas().stream()
                .anyMatch(problema -> problema.contains("sufixo")));
    }

    @Test
    void pontuacaoPermaneceNoIntervalo() {
        for (String senha : new String[]{
                "a", "!!!!!!!!", "aaaaaaa", "123456789012345678901234",
                "qwertyuiop", "Senha!Senha!Senha!Senha!", " A1!a1!a1!a1!a1! "}) {
            AnaliseSenha analise = analisador.analisar(senha);
            assertTrue(analise.pontuacao() >= 0 && analise.pontuacao() <= 100,
                    () -> "Pontuação fora do intervalo para " + senha);
        }
    }

    @Test
    void senhaNulaEhRejeitada() {
        assertThrows(IllegalArgumentException.class, () -> analisador.analisar(null));
    }

    @Test
    void representacaoNaoExpoeSenha() {
        AnaliseSenha analise = analisador.analisar("Segredo!Muito#Forte9");
        assertFalse(analise.toString().contains("Segredo"));
    }
}

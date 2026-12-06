package br.com.passwarriors.passguardian.security.password;

import java.util.List;

/**
 * Resultado da análise heurística de uma senha.
 *
 * <p>O objeto não guarda a senha original. Apenas metadados, problemas e
 * recomendações são retornados para a interface e para a persistência dos
 * campos {@code forca} e {@code nivel_forca}.</p>
 *
 * @param pontuacao pontuação entre 0 e 100
 * @param classificacao classificação qualitativa
 * @param comprimento quantidade de caracteres analisados
 * @param gruposCaracteres quantidade de grupos presentes (0 a 4)
 * @param possuiPadraoPerigoso indica sequência, repetição, palavra comum,
 *                            data, sufixo previsível ou espaço nas extremidades
 * @param problemas descrição dos padrões encontrados
 * @param recomendacoes sugestões de melhoria
 */
public record AnaliseSenha(int pontuacao,
                           ClassificacaoSenha classificacao,
                           int comprimento,
                           int gruposCaracteres,
                           boolean possuiPadraoPerigoso,
                           List<String> problemas,
                           List<String> recomendacoes) {

    public AnaliseSenha {
        if (classificacao == null) {
            throw new IllegalArgumentException("A classificação da senha é obrigatória.");
        }
        if (pontuacao < 0 || pontuacao > 100) {
            throw new IllegalArgumentException("A pontuação deve estar entre 0 e 100.");
        }
        if (comprimento < 0) {
            throw new IllegalArgumentException("O comprimento não pode ser negativo.");
        }
        if (gruposCaracteres < 0 || gruposCaracteres > 4) {
            throw new IllegalArgumentException("A quantidade de grupos deve estar entre 0 e 4.");
        }
        problemas = problemas == null ? List.of() : List.copyOf(problemas);
        recomendacoes = recomendacoes == null ? List.of() : List.copyOf(recomendacoes);
    }

    public boolean isForte() {
        return classificacao == ClassificacaoSenha.FORTE;
    }

    public boolean isIntermediaria() {
        return classificacao == ClassificacaoSenha.INTERMEDIARIA;
    }

    public boolean isFraca() {
        return classificacao == ClassificacaoSenha.FRACA;
    }

    /**
     * Não expõe qualquer conteúdo sensível.
     */
    @Override
    public String toString() {
        return "AnaliseSenha{pontuacao=" + pontuacao
                + ", classificacao=" + classificacao
                + ", comprimento=" + comprimento
                + ", gruposCaracteres=" + gruposCaracteres
                + ", possuiPadraoPerigoso=" + possuiPadraoPerigoso
                + ", problemas=" + problemas.size()
                + ", recomendacoes=" + recomendacoes.size()
                + "}";
    }
}

package br.com.passwarriors.passguardian.security.password;

/**
 * Classificação qualitativa produzida pela análise heurística de senhas.
 *
 * <p>A classificação não representa uma garantia criptográfica de segurança;
 * ela apenas resume o resultado da pontuação e dos padrões identificados.</p>
 */
public enum ClassificacaoSenha {

    FRACA("Fraca"),
    INTERMEDIARIA("Intermediária"),
    FORTE("Forte");

    private final String rotulo;

    ClassificacaoSenha(String rotulo) {
        this.rotulo = rotulo;
    }

    public String getRotulo() {
        return rotulo;
    }

    @Override
    public String toString() {
        return rotulo;
    }
}

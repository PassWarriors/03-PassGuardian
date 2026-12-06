package br.com.passwarriors.passguardian.security.password;

/**
 * Senha gerada e sua análise.
 *
 * <p>A senha é um valor transitório. O {@link #toString()} não a expõe, para
 * evitar vazamentos acidentais em logs ou mensagens de erro.</p>
 */
public record SenhaGerada(String senha, AnaliseSenha analise) {

    public SenhaGerada {
        if (senha == null || senha.isEmpty()) {
            throw new IllegalArgumentException("A senha gerada não pode ser vazia.");
        }
        if (analise == null) {
            throw new IllegalArgumentException("A análise da senha gerada é obrigatória.");
        }
    }

    @Override
    public String toString() {
        return "SenhaGerada{senha=[protegida], analise=" + analise + "}";
    }
}

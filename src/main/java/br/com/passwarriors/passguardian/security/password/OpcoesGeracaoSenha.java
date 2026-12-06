package br.com.passwarriors.passguardian.security.password;

/**
 * Opções do gerador de senhas.
 *
 * @param comprimento quantidade de caracteres, entre 4 e 1024
 * @param maiusculas incluir letras maiúsculas
 * @param minusculas incluir letras minúsculas
 * @param numeros incluir dígitos
 * @param simbolos incluir símbolos
 */
public record OpcoesGeracaoSenha(int comprimento,
                                 boolean maiusculas,
                                 boolean minusculas,
                                 boolean numeros,
                                 boolean simbolos) {

    public static final int COMPRIMENTO_PADRAO = 18;
    public static final int COMPRIMENTO_MINIMO = 4;
    public static final int COMPRIMENTO_MAXIMO = 1024;

    public OpcoesGeracaoSenha {
        if (comprimento < COMPRIMENTO_MINIMO || comprimento > COMPRIMENTO_MAXIMO) {
            throw new IllegalArgumentException(
                    "O comprimento deve estar entre " + COMPRIMENTO_MINIMO
                            + " e " + COMPRIMENTO_MAXIMO + " caracteres.");
        }
        if (!maiusculas && !minusculas && !numeros && !simbolos) {
            throw new IllegalArgumentException("Selecione pelo menos um grupo de caracteres.");
        }
        int grupos = (maiusculas ? 1 : 0) + (minusculas ? 1 : 0)
                + (numeros ? 1 : 0) + (simbolos ? 1 : 0);
        if (comprimento < grupos) {
            throw new IllegalArgumentException(
                    "O comprimento deve ser suficiente para incluir um caractere de cada grupo.");
        }
    }

    public static OpcoesGeracaoSenha padrao() {
        return new OpcoesGeracaoSenha(
                COMPRIMENTO_PADRAO, true, true, true, true);
    }

    public int quantidadeGrupos() {
        return (maiusculas ? 1 : 0) + (minusculas ? 1 : 0)
                + (numeros ? 1 : 0) + (simbolos ? 1 : 0);
    }
}

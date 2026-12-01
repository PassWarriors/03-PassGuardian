package br.com.passwarriors.passguardian.security;

import org.bouncycastle.crypto.generators.Argon2BytesGenerator;
import org.bouncycastle.crypto.params.Argon2Parameters;

import java.util.Arrays;

/**
 * Derivação Argon2id compartilhada pelo hash de autenticação e pela chave de
 * encapsulamento (KEK).
 *
 * <p>As duas finalidades usam sais e contextos independentes; o resultado de
 * uma nunca é reutilizado pela outra.</p>
 */
public final class Argon2id {

    private static final int MEMORIA_MINIMA_KB = 8_192;
    private static final int MEMORIA_MAXIMA_KB = 262_144;
    private static final int ITERACOES_MAXIMAS = 10;
    private static final int PARALELISMO_MAXIMO = 4;

    private Argon2id() {
    }

    public static byte[] derivar(char[] senha, byte[] salt, int memoriaKb,
                                 int iteracoes, int paralelismo, int tamanhoBytes) {
        if (senha == null || senha.length == 0) {
            throw new IllegalArgumentException("A senha não pode ser vazia.");
        }
        if (salt == null || salt.length < 8) {
            throw new IllegalArgumentException("O salt deve ter pelo menos 8 bytes.");
        }
        if (memoriaKb < MEMORIA_MINIMA_KB || memoriaKb > MEMORIA_MAXIMA_KB) {
            throw new IllegalArgumentException("Memória Argon2id fora dos limites permitidos.");
        }
        if (iteracoes < 1 || iteracoes > ITERACOES_MAXIMAS) {
            throw new IllegalArgumentException("Iterações Argon2id fora dos limites permitidos.");
        }
        if (paralelismo < 1 || paralelismo > PARALELISMO_MAXIMO) {
            throw new IllegalArgumentException("Paralelismo Argon2id fora dos limites permitidos.");
        }
        if (tamanhoBytes < 16 || tamanhoBytes > 128) {
            throw new IllegalArgumentException("Tamanho de saída Argon2id fora dos limites permitidos.");
        }

        Argon2Parameters parametros = new Argon2Parameters.Builder(Argon2Parameters.ARGON2_id)
                .withVersion(Argon2Parameters.ARGON2_VERSION_13)
                .withSalt(salt)
                .withMemoryAsKB(memoriaKb)
                .withIterations(iteracoes)
                .withParallelism(paralelismo)
                .build();

        Argon2BytesGenerator gerador = new Argon2BytesGenerator();
        gerador.init(parametros);

        byte[] saida = new byte[tamanhoBytes];
        try {
            gerador.generateBytes(senha, saida);
            return saida.clone();
        } finally {
            Arrays.fill(saida, (byte) 0);
        }
    }
}

package br.com.passwarriors.passguardian.security.hashing;

import br.com.passwarriors.passguardian.security.Argon2id;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

/**
 * Hash e verificação da senha de autenticação com Argon2id.
 *
 * <p>Formato armazenado:</p>
 * <pre>argon2id$v=19$m=65536,t=3,p=2$&lt;salt-base64&gt;$&lt;hash-base64&gt;</pre>
 *
 * <p>O hash resultante é exclusivo para autenticação. Ele não é chave de
 * criptografia e não deve ser reutilizado para cifrar credenciais.</p>
 */
public class PasswordHasher {

    private static final String ALGORITMO = "argon2id";
    private static final int VERSAO = 19;
    private static final int MEMORIA_KB = 65_536;
    private static final int ITERACOES = 3;
    private static final int PARALELISMO = 2;
    private static final int TAMANHO_SALT = 16;
    private static final int TAMANHO_HASH = 32;

    private static final int MEMORIA_MINIMA_KB = 8_192;
    private static final int MEMORIA_MAXIMA_KB = 262_144;
    private static final int ITERACOES_MAXIMAS = 10;
    private static final int PARALELISMO_MAXIMO = 4;

    private final SecureRandom aleatorio = new SecureRandom();

    /**
     * Gera um hash Argon2id com salt aleatório.
     *
     * @param senha senha em claro; não é armazenada
     * @return representação textual do hash, pronta para {@code usuarios.senha_hash}
     */
    public String gerarHash(String senha) {
        if (senha == null || senha.isEmpty()) {
            throw new IllegalArgumentException("A senha de autenticação não pode ser vazia.");
        }

        byte[] salt = new byte[TAMANHO_SALT];
        aleatorio.nextBytes(salt);

        char[] caracteres = senha.toCharArray();
        byte[] hash;
        try {
            hash = Argon2id.derivar(
                    caracteres, salt, MEMORIA_KB, ITERACOES, PARALELISMO, TAMANHO_HASH);
        } finally {
            Arrays.fill(caracteres, '\0');
        }

        Base64.Encoder base64 = Base64.getEncoder();
        String hashBase64;
        try {
            hashBase64 = base64.encodeToString(hash);
        } finally {
            Arrays.fill(hash, (byte) 0);
        }

        return ALGORITMO
                + "$v=" + VERSAO
                + "$m=" + MEMORIA_KB + ",t=" + ITERACOES + ",p=" + PARALELISMO
                + "$" + base64.encodeToString(salt)
                + "$" + hashBase64;
    }

    /**
     * Verifica uma senha contra um hash previamente armazenado.
     *
     * @return {@code true} somente se o hash for válido e a senha conferir
     */
    public boolean verificar(String senha, String hashArmazenado) {
        if (senha == null || senha.isEmpty() || hashArmazenado == null) {
            return false;
        }

        String[] partes = hashArmazenado.split("\\$", -1);
        if (partes.length != 5 || !ALGORITMO.equals(partes[0]) || !("v=" + VERSAO).equals(partes[1])) {
            return false;
        }

        ParametrosArgon2 parametros = ParametrosArgon2.parse(partes[2]);
        if (parametros == null) {
            return false;
        }

        byte[] salt;
        byte[] hashEsperado;
        try {
            salt = Base64.getDecoder().decode(partes[3]);
            hashEsperado = Base64.getDecoder().decode(partes[4]);
        } catch (IllegalArgumentException excecao) {
            return false;
        }

        if (salt.length < 8 || hashEsperado.length < 16 || hashEsperado.length > 128) {
            return false;
        }

        byte[] hashCalculado;
        char[] caracteres = senha.toCharArray();
        try {
            hashCalculado = Argon2id.derivar(
                    caracteres, salt,
                    parametros.memoriaKb, parametros.iteracoes, parametros.paralelismo,
                    hashEsperado.length);
            boolean confere = MessageDigest.isEqual(hashEsperado, hashCalculado);
            Arrays.fill(hashCalculado, (byte) 0);
            return confere;
        } finally {
            Arrays.fill(caracteres, '\0');
            Arrays.fill(hashEsperado, (byte) 0);
        }
    }

    private record ParametrosArgon2(int memoriaKb, int iteracoes, int paralelismo) {

        static ParametrosArgon2 parse(String texto) {
            Integer memoria = null;
            Integer iteracoes = null;
            Integer paralelismo = null;

            for (String item : texto.split(",")) {
                String[] chaveValor = item.split("=", -1);
                if (chaveValor.length != 2) {
                    return null;
                }
                try {
                    switch (chaveValor[0]) {
                        case "m" -> memoria = Integer.valueOf(chaveValor[1]);
                        case "t" -> iteracoes = Integer.valueOf(chaveValor[1]);
                        case "p" -> paralelismo = Integer.valueOf(chaveValor[1]);
                        default -> {
                            return null;
                        }
                    }
                } catch (NumberFormatException excecao) {
                    return null;
                }
            }

            if (memoria == null || iteracoes == null || paralelismo == null) {
                return null;
            }
            if (memoria < MEMORIA_MINIMA_KB || memoria > MEMORIA_MAXIMA_KB) {
                return null;
            }
            if (iteracoes < 1 || iteracoes > ITERACOES_MAXIMAS) {
                return null;
            }
            if (paralelismo < 1 || paralelismo > PARALELISMO_MAXIMO) {
                return null;
            }
            return new ParametrosArgon2(memoria, iteracoes, paralelismo);
        }
    }
}

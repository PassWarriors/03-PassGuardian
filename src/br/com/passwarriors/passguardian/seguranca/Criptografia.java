package br.com.passwarriors.passguardian.seguranca;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Criptografia básica do PassGuardian.
 *
 * <p>A senha mestra é derivada com PBKDF2-HMAC-SHA256 e as senhas são
 * cifradas com AES-256-GCM. Cada usuário tem um salt de autenticação e um
 * salt de criptografia; cada senha tem seu próprio IV.</p>
 */
public final class Criptografia {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int ITERACOES = 210_000;
    private static final int TAMANHO_CHAVE = 256;
    private static final int TAMANHO_SALT = 16;
    private static final int TAMANHO_IV = 12;
    private static final int TAMANHO_TAG = 128;

    private static final char[] MAIUSCULAS =
            "ABCDEFGHJKLMNPQRSTUVWXYZ".toCharArray();
    private static final char[] MINUSCULAS =
            "abcdefghijkmnopqrstuvwxyz".toCharArray();
    private static final char[] DIGITOS =
            "23456789".toCharArray();
    private static final char[] SIMBOLOS =
            "!@#$%&*()-_=+[]{};:,.?".toCharArray();
    private static final char[] ALFABETO = criarAlfabeto();

    private Criptografia() {
    }

    public static String gerarSalt() {
        byte[] salt = new byte[TAMANHO_SALT];
        RANDOM.nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    /**
     * Gera uma senha aleatória com o tamanho pedido.
     *
     * <p>Para tamanhos de quatro caracteres ou mais, a senha contém pelo
     * menos uma letra maiúscula, uma minúscula, um dígito e um símbolo,
     * garantindo que a substituição continue atendendo políticas comuns
     * de complexidade.</p>
     *
     * @param tamanho quantidade de caracteres da senha
     * @return senha gerada com {@link SecureRandom}
     */
    public static String gerarSenhaAleatoria(int tamanho) {
        if (tamanho < 1) {
            throw new IllegalArgumentException(
                    "O tamanho da senha deve ser maior que zero.");
        }

        char[] senha = new char[tamanho];

        if (tamanho >= 4) {
            senha[0] = sortear(MAIUSCULAS);
            senha[1] = sortear(MINUSCULAS);
            senha[2] = sortear(DIGITOS);
            senha[3] = sortear(SIMBOLOS);

            for (int i = 4; i < tamanho; i++) {
                senha[i] = sortear(ALFABETO);
            }
        } else {
            for (int i = 0; i < tamanho; i++) {
                senha[i] = sortear(ALFABETO);
            }
        }

        embaralhar(senha);
        return new String(senha);
    }

    public static String hashSenha(String senha, String saltBase64) throws GeneralSecurityException {
        byte[] hash = derivar(senha, saltBase64, TAMANHO_CHAVE);
        return Base64.getEncoder().encodeToString(hash);
    }

    public static boolean verificarSenha(String senha, String saltBase64, String hashBase64)
            throws GeneralSecurityException {

        byte[] esperado = Base64.getDecoder().decode(hashBase64);
        byte[] calculado = Base64.getDecoder().decode(hashSenha(senha, saltBase64));

        return MessageDigest.isEqual(esperado, calculado);
    }

    public static SecretKey derivarChave(String senha, String saltBase64)
            throws GeneralSecurityException {

        byte[] chave = derivar(senha, saltBase64, TAMANHO_CHAVE);
        return new SecretKeySpec(chave, "AES");
    }

    public static TextoCifrado cifrar(String texto, SecretKey chave)
            throws GeneralSecurityException {

        byte[] iv = new byte[TAMANHO_IV];
        RANDOM.nextBytes(iv);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, chave, new GCMParameterSpec(TAMANHO_TAG, iv));

        byte[] textoCifrado = cipher.doFinal(texto.getBytes(StandardCharsets.UTF_8));

        return new TextoCifrado(
                Base64.getEncoder().encodeToString(textoCifrado),
                Base64.getEncoder().encodeToString(iv)
        );
    }

    public static String decifrar(String textoBase64, String ivBase64, SecretKey chave)
            throws GeneralSecurityException {

        byte[] iv = Base64.getDecoder().decode(ivBase64);
        byte[] textoCifrado = Base64.getDecoder().decode(textoBase64);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, chave, new GCMParameterSpec(TAMANHO_TAG, iv));

        byte[] textoClaro = cipher.doFinal(textoCifrado);
        return new String(textoClaro, StandardCharsets.UTF_8);
    }

    private static char[] criarAlfabeto() {
        String todos = new String(MAIUSCULAS)
                + new String(MINUSCULAS)
                + new String(DIGITOS)
                + new String(SIMBOLOS);
        return todos.toCharArray();
    }

    private static char sortear(char[] conjunto) {
        return conjunto[RANDOM.nextInt(conjunto.length)];
    }

    private static void embaralhar(char[] caracteres) {
        for (int i = caracteres.length - 1; i > 0; i--) {
            int j = RANDOM.nextInt(i + 1);
            char temporario = caracteres[i];
            caracteres[i] = caracteres[j];
            caracteres[j] = temporario;
        }
    }

    private static byte[] derivar(String senha, String saltBase64, int bits)
            throws GeneralSecurityException {

        PBEKeySpec spec = new PBEKeySpec(
                senha.toCharArray(),
                Base64.getDecoder().decode(saltBase64),
                ITERACOES,
                bits
        );

        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec)
                    .getEncoded();
        } finally {
            spec.clearPassword();
        }
    }

    /**
     * Texto cifrado e IV, ambos em Base64.
     */
    public static final class TextoCifrado {

        private final String texto;
        private final String iv;

        public TextoCifrado(String texto, String iv) {
            this.texto = texto;
            this.iv = iv;
        }

        public String texto() {
            return texto;
        }

        public String iv() {
            return iv;
        }
    }
}

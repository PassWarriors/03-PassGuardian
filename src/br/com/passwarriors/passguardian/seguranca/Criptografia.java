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
 * <p>A senha mestra é derivada com PBKDF2-HMAC-SHA256 e as credenciais são
 * cifradas com AES-256-GCM. Cada usuário tem um salt de autenticação e um
 * salt de criptografia; cada credencial tem seu próprio IV.</p>
 */
public final class Criptografia {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int ITERACOES = 210_000;
    private static final int TAMANHO_CHAVE = 256;
    private static final int TAMANHO_SALT = 16;
    private static final int TAMANHO_IV = 12;
    private static final int TAMANHO_TAG = 128;

    private Criptografia() {
    }

    public static String gerarSalt() {
        byte[] salt = new byte[TAMANHO_SALT];
        RANDOM.nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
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
    public record TextoCifrado(String texto, String iv) {
    }
}

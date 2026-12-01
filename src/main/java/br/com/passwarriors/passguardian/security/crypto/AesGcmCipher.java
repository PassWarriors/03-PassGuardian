package br.com.passwarriors.passguardian.security.crypto;

import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;

/**
 * Primitiva de criptografia AES-GCM.
 *
 * <p>Parâmetros fixos:</p>
 * <ul>
 *   <li>chave de 256 bits, fornecida pelo chamador;</li>
 *   <li>nonce aleatório de 12 bytes por operação;</li>
 *   <li>tag de autenticação de 128 bits.</li>
 * </ul>
 *
 * <p>Esta classe executa apenas a primitiva. A derivação, o encapsulamento e o
 * desbloqueio da chave ficam em {@link GerenciadorChaves}; a estratégia está
 * documentada em {@code docs/security/security-architecture.md}.</p>
 */
public class AesGcmCipher {

    public static final int TAMANHO_NONCE = 12;
    public static final int TAMANHO_TAG_BITS = 128;
    public static final int TAMANHO_CHAVE_BITS = 256;

    private static final String TRANSFORMACAO = "AES/GCM/NoPadding";

    private final SecureRandom aleatorio = new SecureRandom();

    /**
     * Gera uma chave AES de 256 bits. Usada apenas em testes e em fluxos
     * autorizados que já tenham uma estratégia de proteção da chave.
     */
    public SecretKey gerarChave() {
        try {
            KeyGenerator gerador = KeyGenerator.getInstance("AES");
            gerador.init(TAMANHO_CHAVE_BITS, aleatorio);
            return gerador.generateKey();
        } catch (GeneralSecurityException excecao) {
            throw new CriptografiaException("Não foi possível gerar a chave AES.", excecao);
        }
    }

    public TextoCifrado cifrar(String textoClaro, SecretKey chave) {
        if (textoClaro == null) {
            throw new IllegalArgumentException("O texto a cifrar não pode ser nulo.");
        }
        byte[] claro = textoClaro.getBytes(StandardCharsets.UTF_8);
        try {
            return cifrar(claro, chave);
        } finally {
            Arrays.fill(claro, (byte) 0);
        }
    }

    public TextoCifrado cifrar(byte[] claro, SecretKey chave) {
        if (claro == null || claro.length == 0) {
            throw new IllegalArgumentException("O texto a cifrar não pode ser vazio.");
        }
        validarChave(chave);

        byte[] nonce = new byte[TAMANHO_NONCE];
        aleatorio.nextBytes(nonce);

        try {
            Cipher cifrador = Cipher.getInstance(TRANSFORMACAO);
            cifrador.init(Cipher.ENCRYPT_MODE, chave, new GCMParameterSpec(TAMANHO_TAG_BITS, nonce));
            byte[] cifrado = cifrador.doFinal(claro);
            return new TextoCifrado(cifrado, nonce);
        } catch (GeneralSecurityException excecao) {
            throw new CriptografiaException("Falha ao cifrar a credencial.", excecao);
        }
    }

    public String decifrar(byte[] conteudo, byte[] nonce, SecretKey chave) {
        byte[] claro = decifrarBytes(conteudo, nonce, chave);
        try {
            return new String(claro, StandardCharsets.UTF_8);
        } finally {
            Arrays.fill(claro, (byte) 0);
        }
    }

    /**
     * Decifra e devolve os bytes em claro. O chamador é responsável por
     * limpar o array retornado depois do uso.
     */
    public byte[] decifrarBytes(byte[] conteudo, byte[] nonce, SecretKey chave) {
        if (conteudo == null || conteudo.length == 0) {
            throw new IllegalArgumentException("O texto cifrado não pode ser vazio.");
        }
        validarNonce(nonce);
        validarChave(chave);

        try {
            Cipher cifrador = Cipher.getInstance(TRANSFORMACAO);
            cifrador.init(Cipher.DECRYPT_MODE, chave, new GCMParameterSpec(TAMANHO_TAG_BITS, nonce));
            return cifrador.doFinal(conteudo);
        } catch (AEADBadTagException excecao) {
            throw new CriptografiaException(
                    "Falha de autenticação ao decifrar a credencial.", excecao);
        } catch (GeneralSecurityException excecao) {
            throw new CriptografiaException("Falha ao decifrar a credencial.", excecao);
        }
    }

    private static void validarChave(SecretKey chave) {
        if (chave == null) {
            throw new IllegalArgumentException("A chave AES é obrigatória.");
        }
        if (!"AES".equalsIgnoreCase(chave.getAlgorithm())) {
            throw new IllegalArgumentException("A chave informada não é uma chave AES.");
        }
        byte[] material = chave.getEncoded();
        if (material == null || material.length != TAMANHO_CHAVE_BITS / 8) {
            throw new IllegalArgumentException("A chave AES deve ter 256 bits.");
        }
    }

    private static void validarNonce(byte[] nonce) {
        if (nonce == null || nonce.length != TAMANHO_NONCE) {
            throw new IllegalArgumentException(
                    "O nonce deve ter " + TAMANHO_NONCE + " bytes.");
        }
    }
}

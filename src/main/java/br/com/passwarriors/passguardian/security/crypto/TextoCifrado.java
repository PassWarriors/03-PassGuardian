package br.com.passwarriors.passguardian.security.crypto;

import java.util.Arrays;

/**
 * Resultado de uma operação AES-GCM: texto cifrado com tag de autenticação e
 * nonce usado na operação.
 */
public final class TextoCifrado {

    private final byte[] conteudo;
    private final byte[] nonce;

    public TextoCifrado(byte[] conteudo, byte[] nonce) {
        if (conteudo == null || conteudo.length == 0) {
            throw new IllegalArgumentException("O texto cifrado não pode ser vazio.");
        }
        if (nonce == null || nonce.length != AesGcmCipher.TAMANHO_NONCE) {
            throw new IllegalArgumentException(
                    "O nonce deve ter " + AesGcmCipher.TAMANHO_NONCE + " bytes.");
        }
        this.conteudo = conteudo.clone();
        this.nonce = nonce.clone();
    }

    public byte[] getConteudo() {
        return conteudo.clone();
    }

    public byte[] getNonce() {
        return nonce.clone();
    }

    @Override
    public String toString() {
        return "TextoCifrado{conteudo=[protegido], nonce=[protegido]}";
    }

    /**
     * Não expõe os bytes em logs acidentais.
     */
    public String descricaoSegura() {
        return "TextoCifrado{conteudo=" + conteudo.length + " bytes, nonce=" + nonce.length + " bytes}";
    }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (!(outro instanceof TextoCifrado texto)) {
            return false;
        }
        return Arrays.equals(conteudo, texto.conteudo) && Arrays.equals(nonce, texto.nonce);
    }

    @Override
    public int hashCode() {
        return 31 * Arrays.hashCode(conteudo) + Arrays.hashCode(nonce);
    }
}

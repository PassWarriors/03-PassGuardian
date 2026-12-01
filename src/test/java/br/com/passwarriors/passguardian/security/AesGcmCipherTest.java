package br.com.passwarriors.passguardian.security;

import br.com.passwarriors.passguardian.security.crypto.AesGcmCipher;
import br.com.passwarriors.passguardian.security.crypto.CriptografiaException;
import br.com.passwarriors.passguardian.security.crypto.TextoCifrado;
import org.junit.jupiter.api.Test;

import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import java.security.NoSuchAlgorithmException;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AesGcmCipherTest {

    private final AesGcmCipher aes = new AesGcmCipher();

    @Test
    void cifraEDecifra() {
        SecretKey chave = aes.gerarChave();
        TextoCifrado protegido = aes.cifrar("segredo-da-credencial", chave);

        assertEquals(AesGcmCipher.TAMANHO_NONCE, protegido.getNonce().length);
        assertEquals("segredo-da-credencial",
                aes.decifrar(protegido.getConteudo(), protegido.getNonce(), chave));
    }

    @Test
    void falhaComChaveDiferente() {
        SecretKey chave = aes.gerarChave();
        SecretKey outra = aes.gerarChave();
        TextoCifrado protegido = aes.cifrar("segredo", chave);

        assertThrows(CriptografiaException.class,
                () -> aes.decifrar(protegido.getConteudo(), protegido.getNonce(), outra));
    }

    @Test
    void falhaComTextoCifradoAdulterado() {
        SecretKey chave = aes.gerarChave();
        TextoCifrado protegido = aes.cifrar("segredo", chave);

        byte[] adulterado = protegido.getConteudo();
        adulterado[0] ^= 1;

        assertThrows(CriptografiaException.class,
                () -> aes.decifrar(adulterado, protegido.getNonce(), chave));
    }

    @Test
    void rejeitaNonceComTamanhoInvalido() {
        assertThrows(IllegalArgumentException.class,
                () -> new TextoCifrado(new byte[]{1, 2, 3}, new byte[11]));
    }

    @Test
    void rejeitaChaveDe128Bits() throws NoSuchAlgorithmException {
        KeyGenerator gerador = KeyGenerator.getInstance("AES");
        gerador.init(128);
        SecretKey chave = gerador.generateKey();

        assertThrows(IllegalArgumentException.class, () -> aes.cifrar("segredo", chave));
    }

    @Test
    void copiaDefensivaDoResultado() {
        SecretKey chave = aes.gerarChave();
        TextoCifrado protegido = aes.cifrar("segredo", chave);

        byte[] nonce = protegido.getNonce();
        nonce[0] ^= 1;

        assertFalse(java.util.Arrays.equals(nonce, protegido.getNonce()));
        assertEquals("segredo",
                aes.decifrar(protegido.getConteudo(), protegido.getNonce(), chave));
    }

    @Test
    void toStringNaoExpoeBytes() {
        SecretKey chave = aes.gerarChave();
        TextoCifrado protegido = aes.cifrar("segredo", chave);

        assertEquals("TextoCifrado{conteudo=[protegido], nonce=[protegido]}",
                protegido.toString());
        assertFalse(protegido.toString().contains("segredo"));
    }

    @Test
    void apiDeBytesFunciona() {
        SecretKey chave = aes.gerarChave();
        byte[] claro = {10, 20, 30, 40};
        TextoCifrado protegido = aes.cifrar(claro, chave);

        assertArrayEquals(claro,
                aes.decifrarBytes(protegido.getConteudo(), protegido.getNonce(), chave));
    }
}

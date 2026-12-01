package br.com.passwarriors.passguardian.security.crypto;

/**
 * Falha de criptografia ou de autenticação AES-GCM.
 *
 * <p>A mensagem é intencionalmente genérica para não expor detalhes de
 * chaves, nonces ou texto claro.</p>
 */
public class CriptografiaException extends RuntimeException {

    public CriptografiaException(String mensagem) {
        super(mensagem);
    }

    public CriptografiaException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}

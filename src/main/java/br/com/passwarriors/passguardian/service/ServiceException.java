package br.com.passwarriors.passguardian.service;

/**
 * Erro de regra de negócio ou de validação apresentável ao usuário.
 * Não deve conter detalhes internos de SQL, chaves ou hashes.
 */
public class ServiceException extends RuntimeException {

    public ServiceException(String mensagem) {
        super(mensagem);
    }

    public ServiceException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}

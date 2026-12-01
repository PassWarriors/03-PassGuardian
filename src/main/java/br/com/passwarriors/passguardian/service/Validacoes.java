package br.com.passwarriors.passguardian.service;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Validações comuns dos serviços. Não acessa banco nem criptografia.
 */
final class Validacoes {

    private static final Pattern EMAIL =
            Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private Validacoes() {
    }

    static String textoObrigatorio(String valor, String campo, int tamanhoMaximo) {
        if (valor == null || valor.isBlank()) {
            throw new ServiceException("O campo " + campo + " é obrigatório.");
        }
        String normalizado = valor.trim();
        if (normalizado.length() > tamanhoMaximo) {
            throw new ServiceException(
                    "O campo " + campo + " deve ter no máximo " + tamanhoMaximo + " caracteres.");
        }
        return normalizado;
    }

    static String textoOpcional(String valor, String campo, int tamanhoMaximo) {
        if (valor == null) {
            return null;
        }
        String normalizado = valor.trim();
        if (normalizado.isEmpty()) {
            return null;
        }
        if (normalizado.length() > tamanhoMaximo) {
            throw new ServiceException(
                    "O campo " + campo + " deve ter no máximo " + tamanhoMaximo + " caracteres.");
        }
        return normalizado;
    }

    static String email(String valor) {
        String normalizado = textoObrigatorio(valor, "e-mail", 254).toLowerCase(Locale.ROOT);
        if (!EMAIL.matcher(normalizado).matches()) {
            throw new ServiceException("Informe um e-mail válido.");
        }
        return normalizado;
    }

    static long idPositivo(Long id, String campo) {
        if (id == null || id <= 0) {
            throw new ServiceException("O campo " + campo + " é inválido.");
        }
        return id;
    }

    static void senha(String senha) {
        if (senha == null || senha.isEmpty()) {
            throw new ServiceException("A senha é obrigatória.");
        }
        if (senha.length() < 8) {
            throw new ServiceException("A senha deve ter pelo menos 8 caracteres.");
        }
        if (senha.length() > 1024) {
            throw new ServiceException("A senha excede o tamanho máximo permitido.");
        }
    }
}

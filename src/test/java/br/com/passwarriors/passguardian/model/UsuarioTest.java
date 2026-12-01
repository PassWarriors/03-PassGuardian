package br.com.passwarriors.passguardian.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UsuarioTest {

    @Test
    void toStringNaoExpoeHashes() {
        Usuario usuario = new Usuario(
                1L, "Júlio", "julio@example.com",
                "argon2id$hash-de-autenticacao",
                "hash-de-recuperacao", null);

        String texto = usuario.toString();

        assertTrue(texto.contains("julio@example.com"));
        assertFalse(texto.contains("argon2id$hash-de-autenticacao"));
        assertFalse(texto.contains("hash-de-recuperacao"));
    }
}

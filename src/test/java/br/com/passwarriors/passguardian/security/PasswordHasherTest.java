package br.com.passwarriors.passguardian.security;

import br.com.passwarriors.passguardian.security.hashing.PasswordHasher;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordHasherTest {

    private final PasswordHasher hasher = new PasswordHasher();

    @Test
    void geraHashNoFormatoEsperado() {
        String hash = hasher.gerarHash("SenhaMuitoForte!123");

        assertTrue(hash.startsWith("argon2id$v=19$m=65536,t=3,p=2$"));
        assertEquals(5, hash.split("\\$", -1).length);
    }

    @Test
    void verificaSenhaCorreta() {
        String hash = hasher.gerarHash("SenhaMuitoForte!123");

        assertTrue(hasher.verificar("SenhaMuitoForte!123", hash));
    }

    @Test
    void rejeitaSenhaIncorreta() {
        String hash = hasher.gerarHash("SenhaMuitoForte!123");

        assertFalse(hasher.verificar("SenhaErrada!123", hash));
    }

    @Test
    void geraHashesDiferentesParaAMesmaSenha() {
        String primeiro = hasher.gerarHash("SenhaMuitoForte!123");
        String segundo = hasher.gerarHash("SenhaMuitoForte!123");

        assertNotEquals(primeiro, segundo);
    }

    @Test
    void rejeitaHashMalformado() {
        assertFalse(hasher.verificar("qualquer", "texto-invalido"));
        assertFalse(hasher.verificar("qualquer", "argon2id$v=19$m=65536,t=3,p=2$abc"));
    }

    @Test
    void rejeitaSenhaVazia() {
        assertThrows(IllegalArgumentException.class, () -> hasher.gerarHash(""));
        assertThrows(IllegalArgumentException.class, () -> hasher.gerarHash(null));
    }
}

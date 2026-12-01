package br.com.passwarriors.passguardian.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CredencialTest {

    @Test
    void copiaDefensivamenteSenhaCifradaENonce() {
        byte[] senha = {1, 2, 3};
        byte[] nonce = new byte[12];
        Credencial credencial = new Credencial();
        credencial.setSenhaCifrada(senha);
        credencial.setNonce(nonce);

        senha[0] = 9;
        nonce[0] = 9;

        assertArrayEquals(new byte[]{1, 2, 3}, credencial.getSenhaCifrada());
        assertArrayEquals(new byte[12], credencial.getNonce());

        byte[] retornado = credencial.getSenhaCifrada();
        retornado[0] = 7;
        assertEquals(1, credencial.getSenhaCifrada()[0]);
    }

    @Test
    void toStringNaoExpoeSenhaCifradaNemNonce() {
        Credencial credencial = new Credencial();
        credencial.setTitulo("Banco");
        credencial.setLogin("usuario");
        credencial.setSenhaCifrada(new byte[]{1, 2, 3});
        credencial.setNonce(new byte[12]);

        String texto = credencial.toString();

        assertTrue(texto.contains("[protegida]"));
        assertTrue(texto.contains("[protegido]"));
        assertFalse(texto.contains("1, 2, 3"));
    }

    @Test
    void aceitaCategoriaNula() {
        Credencial credencial = new Credencial();
        credencial.setCategoria(null);

        assertEquals(null, credencial.getCategoria());
    }
}

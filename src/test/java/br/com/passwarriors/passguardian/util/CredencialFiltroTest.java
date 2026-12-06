package br.com.passwarriors.passguardian.util;

import br.com.passwarriors.passguardian.model.Categoria;
import br.com.passwarriors.passguardian.model.Cofre;
import br.com.passwarriors.passguardian.model.Credencial;
import br.com.passwarriors.passguardian.model.Usuario;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CredencialFiltroTest {

    private final Usuario usuario = usuario();
    private final Cofre pessoal = new Cofre(1L, usuario, "Pessoal", LocalDateTime.now());
    private final Cofre trabalho = new Cofre(2L, usuario, "Trabalho", LocalDateTime.now());
    private final Categoria email = new Categoria(1L, usuario, "E-mail");
    private final Categoria banco = new Categoria(2L, usuario, "Bancos");

    private final Credencial gmail = credencial("Gmail", "julio@gmail.com",
            "https://mail.google.com", pessoal, email);
    private final Credencial bancoDoBrasil = credencial("Banco do Brasil", "1234-5",
            "https://bb.com.br", pessoal, banco);
    private final Credencial vpn = credencial("VPN da empresa", "julio.silva",
            null, trabalho, null);
    private final Credencial semCategoria = credencial("Fórum", "julio",
            null, trabalho, null);

    private final List<Credencial> todas = List.of(
            gmail, bancoDoBrasil, vpn, semCategoria);

    @Test
    void buscaPorTituloLoginUrlCategoriaECofreIgnorandoCaixa() {
        assertEquals(List.of(gmail),
                CredencialFiltro.filtrar(todas, "GMAIL", null, null));
        assertEquals(List.of(gmail),
                CredencialFiltro.filtrar(todas, "julio@gmail", null, null));
        assertEquals(List.of(bancoDoBrasil),
                CredencialFiltro.filtrar(todas, "bb.com", null, null));
        assertEquals(List.of(gmail, bancoDoBrasil),
                CredencialFiltro.filtrar(todas, "pessoal", null, null));
        assertEquals(List.of(bancoDoBrasil),
                CredencialFiltro.filtrar(todas, "bancos", null, null));
    }

    @Test
    void filtraPorCategoriaECofreSimultaneamente() {
        assertEquals(List.of(gmail),
                CredencialFiltro.filtrar(todas, null, email.getId(), pessoal.getId()));
        assertEquals(List.of(vpn, semCategoria),
                CredencialFiltro.filtrar(todas, null, null, trabalho.getId()));
        assertEquals(List.of(vpn),
                CredencialFiltro.filtrar(todas, "vpn", null, trabalho.getId()));
        assertTrue(CredencialFiltro.filtrar(
                todas, null, banco.getId(), trabalho.getId()).isEmpty());
    }

    @Test
    void termoEmBrancoNaoFiltra() {
        assertEquals(4, CredencialFiltro.filtrar(todas, null, null, null).size());
        assertEquals(4, CredencialFiltro.filtrar(todas, "   ", null, null).size());
        assertEquals(4, CredencialFiltro.filtrar(todas, "", null, null).size());
    }

    @Test
    void termoSemCorrespondenciaDevolveListaVazia() {
        assertTrue(CredencialFiltro.filtrar(todas, "inexistente", null, null).isEmpty());
    }

    @Test
    void entradaVaziaOuNulaDevolveListaImutavelVazia() {
        assertTrue(CredencialFiltro.filtrar(null, "x", null, null).isEmpty());
        assertTrue(CredencialFiltro.filtrar(List.of(), "x", null, null).isEmpty());
    }

    @Test
    void naoModificaAListaOriginal() {
        CredencialFiltro.filtrar(todas, "vpn", null, null);
        assertEquals(4, todas.size());
    }

    private static Credencial credencial(String titulo, String login, String url,
                                         Cofre cofre, Categoria categoria) {
        Credencial credencial = new Credencial(
                titulo, login, new byte[]{1}, new byte[]{2}, cofre, categoria);
        credencial.setUrl(url);
        return credencial;
    }

    private static Usuario usuario() {
        Usuario usuario = new Usuario();
        usuario.setId(10L);
        usuario.setNome("Júlio");
        usuario.setEmail("julio@example.com");
        return usuario;
    }
}

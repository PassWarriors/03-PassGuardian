package br.com.passwarriors.passguardian.integration.hibp;

import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HibpClientTest {

    @Test
    void calculaSha1Conhecido() {
        assertEquals("5BAA61E4C9B93F3F0682250B6CF8331B7EE68FD8",
                HibpClient.sha1Hex("password"));
    }

    @Test
    void encontraSufixoNaResposta() {
        String corpo = """
                0018A45C4D1DEF81644B54AB7F969B88D65:1
                00D4F6E8FA6EECAD2A3AA415EEC418D38EC:2
                1DEF81644B54AB7F969B88D65:42
                """;

        ResultadoHibp resultado = HibpClient.interpretar(
                corpo, "1DEF81644B54AB7F969B88D65");

        assertTrue(resultado.isVazada());
        assertEquals(42, resultado.ocorrencias());
    }

    @Test
    void retornaNaoVazadaQuandoSufixoNaoExiste() {
        String corpo = "0018A45C4D1DEF81644B54AB7F969B88D65:1\n";

        ResultadoHibp resultado = HibpClient.interpretar(
                corpo, "FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF");

        assertEquals(ResultadoHibp.Status.NAO_VAZADA, resultado.status());
        assertEquals(0, resultado.ocorrencias());
    }

    @Test
    void retornaIndisponivelParaContagemInvalida() {
        String corpo = "1DEF81644B54AB7F969B88D65:invalido\n";

        ResultadoHibp resultado = HibpClient.interpretar(
                corpo, "1DEF81644B54AB7F969B88D65");

        assertEquals(ResultadoHibp.Status.INDISPONIVEL, resultado.status());
    }

    @Test
    void retornaIndisponivelQuandoServidorFalha() {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(1))
                .build();
        HibpClient cliente = new HibpClient(httpClient, URI.create("http://127.0.0.1:1/range/"));

        assertEquals(ResultadoHibp.Status.INDISPONIVEL,
                cliente.consultar("password").status());
    }
}

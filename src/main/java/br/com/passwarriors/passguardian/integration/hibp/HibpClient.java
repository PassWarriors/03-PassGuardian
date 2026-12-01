package br.com.passwarriors.passguardian.integration.hibp;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.Arrays;
import java.util.HexFormat;

/**
 * Cliente do Have I Been Pwned — Pwned Passwords, usando k-Anonymity.
 *
 * <p>Somente os cinco primeiros caracteres do SHA-1 da senha são enviados.
 * O restante do hash é comparado localmente. A senha e o hash completo nunca
 * são transmitidos nem registrados.</p>
 */
public class HibpClient {

    private static final URI URL_PADRAO = URI.create("https://api.pwnedpasswords.com/range/");
    private static final Duration TIMEOUT_CONEXAO = Duration.ofSeconds(5);
    private static final Duration TIMEOUT_REQUISICAO = Duration.ofSeconds(8);
    private static final String USER_AGENT = "PASSGUARDIAN/0.1";

    private final HttpClient httpClient;
    private final URI urlBase;

    public HibpClient() {
        this(HttpClient.newBuilder()
                        .connectTimeout(TIMEOUT_CONEXAO)
                        .followRedirects(HttpClient.Redirect.NORMAL)
                        .build(),
                URL_PADRAO);
    }

    public HibpClient(HttpClient httpClient, URI urlBase) {
        if (httpClient == null || urlBase == null) {
            throw new IllegalArgumentException("Cliente HTTP e URL base são obrigatórios.");
        }
        this.httpClient = httpClient;
        this.urlBase = urlBase;
    }

    /**
     * Consulta o HIBP para uma senha.
     *
     * @param senha senha em claro; usada apenas para calcular o SHA-1 local
     * @return resultado da consulta, incluindo o caso de indisponibilidade
     */
    public ResultadoHibp consultar(String senha) {
        if (senha == null || senha.isEmpty()) {
            throw new IllegalArgumentException("A senha a consultar não pode ser vazia.");
        }

        String hash = sha1Hex(senha);
        String prefixo = hash.substring(0, 5);
        String sufixo = hash.substring(5);

        HttpRequest requisicao = HttpRequest.newBuilder(urlBase.resolve(prefixo))
                .timeout(TIMEOUT_REQUISICAO)
                .header("User-Agent", USER_AGENT)
                .header("Add-Padding", "true")
                .GET()
                .build();

        try {
            HttpResponse<String> resposta = httpClient.send(
                    requisicao, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            if (resposta.statusCode() != 200) {
                return ResultadoHibp.indisponivel();
            }
            return interpretar(resposta.body(), sufixo);
        } catch (IOException excecao) {
            return ResultadoHibp.indisponivel();
        } catch (InterruptedException excecao) {
            Thread.currentThread().interrupt();
            return ResultadoHibp.indisponivel();
        }
    }

    static ResultadoHibp interpretar(String corpo, String sufixoProcurado) {
        if (corpo == null || corpo.isBlank()) {
            return ResultadoHibp.indisponivel();
        }

        for (String linha : corpo.split("\\R")) {
            int separador = linha.indexOf(':');
            if (separador <= 0) {
                continue;
            }

            String sufixo = linha.substring(0, separador).trim();
            if (!sufixo.equalsIgnoreCase(sufixoProcurado)) {
                continue;
            }

            try {
                long ocorrencias = Long.parseLong(linha.substring(separador + 1).trim());
                return ocorrencias > 0
                        ? ResultadoHibp.vazada(ocorrencias)
                        : ResultadoHibp.naoVazada();
            } catch (NumberFormatException excecao) {
                return ResultadoHibp.indisponivel();
            }
        }

        return ResultadoHibp.naoVazada();
    }

    static String sha1Hex(String senha) {
        byte[] bytes = senha.getBytes(StandardCharsets.UTF_8);
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            byte[] hash = digest.digest(bytes);
            try {
                return HexFormat.of().withUpperCase().formatHex(hash);
            } finally {
                Arrays.fill(hash, (byte) 0);
            }
        } catch (NoSuchAlgorithmException excecao) {
            throw new IllegalStateException("SHA-1 não está disponível na JVM.", excecao);
        } finally {
            Arrays.fill(bytes, (byte) 0);
        }
    }

    /**
     * Exposto apenas para diagnóstico seguro, sem revelar hashes.
     */
    @Override
    public String toString() {
        return "HibpClient{urlBase=" + urlBase + "}";
    }
}

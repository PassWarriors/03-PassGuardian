package br.com.passwarriors.passguardian.seguranca;

import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;

/**
 * Consulta a API Pwned Passwords (Have I Been Pwned).
 *
 * <p>A senha nunca é enviada para a API. O programa calcula o SHA-1
 * localmente, envia apenas os 5 primeiros caracteres do hash e procura o
 * restante na resposta. Esse modelo é chamado de k-anonymity.</p>
 *
 * <p>A consulta usa o cabeçalho {@code Add-Padding} para que o tamanho da
 * resposta não revele qual prefixo foi pesquisado. O valor retornado é a
 * quantidade de vezes que a senha apareceu em vazamentos públicos; zero
 * significa que ela não foi encontrada.</p>
 */
public final class VerificadorVazamentos {

    public static final String URL_API = "https://api.pwnedpasswords.com/range/";

    private static final String AGENTE = "PassGuardian";
    private static final Duration LIMITE_CONEXAO = Duration.ofSeconds(10);
    private static final Duration LIMITE_RESPOSTA = Duration.ofSeconds(20);

    /**
     * Verifica se uma senha aparece na base pública do Pwned Passwords.
     *
     * @param senha senha em texto claro; ela não sai deste computador
     * @return quantidade de ocorrências encontradas, ou zero se não houver
     * @throws IOException          quando a API não pode ser consultada
     * @throws InterruptedException quando a thread é interrompida
     */
    public long verificar(String senha) throws IOException, InterruptedException {
        if (senha == null || senha.isEmpty()) {
            throw new IllegalArgumentException("Informe uma senha para verificar.");
        }

        String hash = sha1Hex(senha);
        String prefixo = hash.substring(0, 5);
        String sufixo = hash.substring(5);

        HttpRequest requisicao = HttpRequest.newBuilder()
                .uri(URI.create(URL_API + prefixo))
                .timeout(LIMITE_RESPOSTA)
                .header("User-Agent", AGENTE)
                .header("Add-Padding", "true")
                .header("Accept", "text/plain")
                .GET()
                .build();

        HttpResponse<String> resposta;

        try (HttpClient cliente = HttpClient.newBuilder()
                .connectTimeout(LIMITE_CONEXAO)
                .build()) {

            try {
                resposta = cliente.send(
                        requisicao,
                        HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            } catch (HttpTimeoutException e) {
                throw new IOException(
                        "A consulta ao Pwned Passwords demorou demais. Tente novamente.", e);
            } catch (ConnectException e) {
                throw new IOException(
                        "Não foi possível conectar ao Pwned Passwords. "
                        + "Verifique sua conexão com a internet.", e);
            } catch (IOException e) {
                throw new IOException(
                        "Não foi possível consultar o Pwned Passwords. "
                        + "Verifique sua conexão com a internet.", e);
            }
        }

        if (resposta.statusCode() == 429) {
            throw new IOException(
                    "Muitas consultas ao Pwned Passwords em pouco tempo. "
                    + "Aguarde alguns instantes e tente novamente.");
        }

        if (resposta.statusCode() == 503) {
            throw new IOException(
                    "O Pwned Passwords está temporariamente indisponível. "
                    + "Tente novamente mais tarde.");
        }

        if (resposta.statusCode() != 200) {
            throw new IOException(
                    "O Pwned Passwords respondeu com HTTP "
                    + resposta.statusCode() + ".");
        }

        return procurarSufixo(resposta.body(), sufixo);
    }

    private static long procurarSufixo(String corpo, String sufixo) throws IOException {
        for (String linha : corpo.split("\\R")) {
            int separador = linha.indexOf(':');

            if (separador <= 0) {
                continue;
            }

            String sufixoResposta = linha.substring(0, separador);

            if (!sufixoResposta.equalsIgnoreCase(sufixo)) {
                continue;
            }

            try {
                return Long.parseLong(linha.substring(separador + 1).trim());
            } catch (NumberFormatException e) {
                throw new IOException(
                        "O Pwned Passwords retornou uma contagem inválida.", e);
            }
        }

        return 0;
    }

    private static String sha1Hex(String senha) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            byte[] hash = digest.digest(senha.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().withUpperCase().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-1 não está disponível.", e);
        }
    }
}

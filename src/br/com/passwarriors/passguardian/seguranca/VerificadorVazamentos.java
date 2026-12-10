package br.com.passwarriors.passguardian.seguranca;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.ConnectException;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;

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
    private static final int LIMITE_CONEXAO_MS = 10_000;
    private static final int LIMITE_RESPOSTA_MS = 20_000;

    /**
     * Verifica se uma senha aparece na base pública do Pwned Passwords.
     *
     * @param senha senha em texto claro; ela não sai deste computador
     * @return quantidade de ocorrências encontradas, ou zero se não houver
     * @throws IOException quando a API não pode ser consultada
     */
    public long verificar(String senha) throws IOException {
        if (senha == null || senha.isEmpty()) {
            throw new IllegalArgumentException("Informe uma senha para verificar.");
        }

        String hash = sha1Hex(senha);
        String prefixo = hash.substring(0, 5);
        String sufixo = hash.substring(5);

        int status;
        String corpo;

        HttpURLConnection conexao = null;

        try {
            URL url = new URL(URL_API + prefixo);
            conexao = (HttpURLConnection) url.openConnection();
            conexao.setRequestMethod("GET");
            conexao.setConnectTimeout(LIMITE_CONEXAO_MS);
            conexao.setReadTimeout(LIMITE_RESPOSTA_MS);
            conexao.setRequestProperty("User-Agent", AGENTE);
            conexao.setRequestProperty("Add-Padding", "true");
            conexao.setRequestProperty("Accept", "text/plain");

            status = conexao.getResponseCode();
            corpo = status == 200 ? lerResposta(conexao) : "";
        } catch (SocketTimeoutException e) {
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
        } finally {
            if (conexao != null) {
                conexao.disconnect();
            }
        }

        if (status == 429) {
            throw new IOException(
                    "Muitas consultas ao Pwned Passwords em pouco tempo. "
                    + "Aguarde alguns instantes e tente novamente.");
        }

        if (status == 503) {
            throw new IOException(
                    "O Pwned Passwords está temporariamente indisponível. "
                    + "Tente novamente mais tarde.");
        }

        if (status != 200) {
            throw new IOException(
                    "O Pwned Passwords respondeu com HTTP "
                    + status + ".");
        }

        return procurarSufixo(corpo, sufixo);
    }

    private static String lerResposta(HttpURLConnection conexao) throws IOException {
        StringBuilder corpo = new StringBuilder();

        try (InputStream entrada = conexao.getInputStream();
             BufferedReader leitor = new BufferedReader(
                     new InputStreamReader(entrada, StandardCharsets.UTF_8))) {

            String linha;

            while ((linha = leitor.readLine()) != null) {
                corpo.append(linha).append('\n');
            }
        }

        return corpo.toString();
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
            StringBuilder hexadecimal = new StringBuilder(hash.length * 2);

            for (byte valor : hash) {
                hexadecimal.append(Character.forDigit((valor >> 4) & 0x0F, 16));
                hexadecimal.append(Character.forDigit(valor & 0x0F, 16));
            }

            return hexadecimal.toString().toUpperCase(Locale.ROOT);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-1 não está disponível.", e);
        }
    }
}

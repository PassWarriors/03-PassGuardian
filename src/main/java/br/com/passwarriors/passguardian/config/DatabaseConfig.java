package br.com.passwarriors.passguardian.config;

import java.util.Objects;

/**
 * Configuração de conexão com o MySQL.
 *
 * <p>Os valores são lidos exclusivamente de variáveis de ambiente. A senha
 * nunca é impressa em {@link #toString()} nem em mensagens de erro.</p>
 */
public final class DatabaseConfig {

    public static final String ENV_URL = "PASSGUARDIAN_DB_URL";
    public static final String ENV_USER = "PASSGUARDIAN_DB_USER";
    public static final String ENV_PASSWORD = "PASSGUARDIAN_DB_PASSWORD";

    private final String url;
    private final String usuario;
    private final String senha;

    public DatabaseConfig(String url, String usuario, String senha) {
        this.url = exigirNaoVazio(url, ENV_URL);
        this.usuario = exigirNaoVazio(usuario, ENV_USER);
        this.senha = Objects.requireNonNull(senha, "A variável " + ENV_PASSWORD + " é obrigatória.");
    }

    /**
     * Lê a configuração das variáveis de ambiente do processo.
     *
     * @throws IllegalStateException se alguma variável estiver ausente ou vazia
     */
    public static DatabaseConfig fromEnvironment() {
        return new DatabaseConfig(
                System.getenv(ENV_URL),
                System.getenv(ENV_USER),
                System.getenv(ENV_PASSWORD));
    }

    private static String exigirNaoVazio(String valor, String variavel) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalStateException(
                    "A variável de ambiente " + variavel + " é obrigatória e não pode ser vazia.");
        }
        return valor;
    }

    public String getUrl() {
        return url;
    }

    public String getUsuario() {
        return usuario;
    }

    public String getSenha() {
        return senha;
    }

    @Override
    public String toString() {
        return "DatabaseConfig{url='" + url + "', usuario='" + usuario + "', senha=[protegida]}";
    }
}

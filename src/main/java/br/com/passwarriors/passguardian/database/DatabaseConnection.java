package br.com.passwarriors.passguardian.database;

import br.com.passwarriors.passguardian.config.DatabaseConfig;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Fábrica de conexões JDBC com o MySQL.
 *
 * <p>Não contém SQL de domínio nem gerencia transações de negócio. Cada
 * chamada cria uma nova conexão; o chamador é responsável por fechá-la,
 * preferencialmente com try-with-resources.</p>
 */
public final class DatabaseConnection {

    private final DatabaseConfig config;

    public DatabaseConnection(DatabaseConfig config) {
        this.config = config;
    }

    public static DatabaseConnection fromEnvironment() {
        return new DatabaseConnection(DatabaseConfig.fromEnvironment());
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(
                config.getUrl(),
                config.getUsuario(),
                config.getSenha());
    }

    public DatabaseConfig getConfig() {
        return config;
    }
}

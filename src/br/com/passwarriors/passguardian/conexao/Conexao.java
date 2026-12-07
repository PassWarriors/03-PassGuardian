package br.com.passwarriors.passguardian.conexao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Conexão JDBC com o MySQL.
 *
 * <p>Altere as constantes abaixo para o MySQL da sua máquina. O padrão
 * aponta para a instância isolada usada no desenvolvimento local.</p>
 */
public class Conexao {

    public static final String NOME_BANCO = "dbPassGuardian";

    private static final String HOST = "127.0.0.1";
    private static final String PORTA = "3307";
    private static final String USUARIO = "root";
    private static final String SENHA = "";
    private static final String PARAMETROS =
            "useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8";

    private static final String URL_SERVIDOR =
            "jdbc:mysql://" + HOST + ":" + PORTA + "/?" + PARAMETROS;
    private static final String URL_BANCO =
            "jdbc:mysql://" + HOST + ":" + PORTA + "/" + NOME_BANCO + "?" + PARAMETROS;

    public Connection getConexaoServidor() throws SQLException {
        return DriverManager.getConnection(URL_SERVIDOR, USUARIO, SENHA);
    }

    public Connection getConexaoPassGuardian() throws SQLException {
        return DriverManager.getConnection(URL_BANCO, USUARIO, SENHA);
    }

    public String getEndereco() {
        return HOST + ":" + PORTA;
    }

    public boolean testarConexao() {
        try (Connection conexao = getConexaoServidor()) {
            boolean valida = conexao.isValid(2);
            System.out.println("Conexão com MySQL estabelecida!");
            return valida;
        } catch (SQLException e) {
            System.out.println("Falha na conexão com MySQL!");
            System.out.println("Motivo: " + e.getMessage());
            return false;
        }
    }

    public void verificarVersao() {
        try (Connection conexao = getConexaoServidor()) {
            String versao = conexao.getMetaData().getDatabaseProductVersion();
            System.out.println("Versão do MySQL: " + versao);
        } catch (SQLException e) {
            System.out.println("Não foi possível verificar a versão do MySQL.");
        }
    }
}

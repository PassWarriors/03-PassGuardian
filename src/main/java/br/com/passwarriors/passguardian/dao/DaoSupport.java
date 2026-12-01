package br.com.passwarriors.passguardian.dao;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;

/**
 * Utilitários internos dos DAOs. Não contém SQL de domínio nem regras de
 * negócio; apenas conversões entre JDBC e tipos Java.
 */
final class DaoSupport {

    private DaoSupport() {
    }

    static long obterChaveGerada(PreparedStatement comando, String entidade) throws SQLException {
        try (ResultSet chaves = comando.getGeneratedKeys()) {
            if (!chaves.next()) {
                throw new SQLException("O banco não retornou a chave gerada para " + entidade + ".");
            }
            return chaves.getLong(1);
        }
    }

    static LocalDateTime getLocalDateTime(ResultSet resultado, String coluna) throws SQLException {
        Timestamp valor = resultado.getTimestamp(coluna);
        return valor == null ? null : valor.toLocalDateTime();
    }

    static Integer getInteger(ResultSet resultado, String coluna) throws SQLException {
        int valor = resultado.getInt(coluna);
        return resultado.wasNull() ? null : valor;
    }

    static Long getLongOuNull(ResultSet resultado, String coluna) throws SQLException {
        long valor = resultado.getLong(coluna);
        return resultado.wasNull() ? null : valor;
    }

    static void setLongOuNull(PreparedStatement comando, int indice, Long valor) throws SQLException {
        if (valor == null) {
            comando.setNull(indice, Types.BIGINT);
        } else {
            comando.setLong(indice, valor);
        }
    }

    static void setIntegerOuNull(PreparedStatement comando, int indice, Integer valor) throws SQLException {
        if (valor == null) {
            comando.setNull(indice, Types.INTEGER);
        } else {
            comando.setInt(indice, valor);
        }
    }
}

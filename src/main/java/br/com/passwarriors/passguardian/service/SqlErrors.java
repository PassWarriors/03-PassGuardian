package br.com.passwarriors.passguardian.service;

import java.sql.SQLException;

/**
 * Reconhece erros de integridade do MySQL para traduzi-los em mensagens de
 * negócio. Códigos: 1062 (duplicidade), 1451/1452 (chave estrangeira).
 */
final class SqlErrors {

    private static final int DUPLICIDADE = 1062;
    private static final int FK_PAI_COM_FILHOS = 1451;
    private static final int FK_FILHO_SEM_PAI = 1452;

    private SqlErrors() {
    }

    static boolean ehDuplicidade(SQLException excecao) {
        return excecao.getErrorCode() == DUPLICIDADE;
    }

    static boolean ehViolacaoDeChaveEstrangeira(SQLException excecao) {
        int codigo = excecao.getErrorCode();
        return codigo == FK_PAI_COM_FILHOS || codigo == FK_FILHO_SEM_PAI;
    }
}

package br.com.passwarriors.passguardian.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/**
 * Acesso à tabela {@code chaves_usuario}.
 *
 * <p>Persiste somente material já protegido. Não deriva chaves, não cifra e
 * não decifra.</p>
 */
public class ChaveUsuarioDAO {

    public void inserir(Connection conexao, RegistroChaveUsuario registro) throws SQLException {
        String sql = "INSERT INTO chaves_usuario "
                + "(usuario_id, versao, kdf_salt, kdf_memoria_kb, kdf_iteracoes, "
                + "kdf_paralelismo, dek_cifrada, dek_nonce) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, registro.usuarioId());
            comando.setInt(2, registro.versao());
            comando.setBytes(3, registro.kdfSalt());
            comando.setInt(4, registro.kdfMemoriaKb());
            comando.setInt(5, registro.kdfIteracoes());
            comando.setInt(6, registro.kdfParalelismo());
            comando.setBytes(7, registro.dekCifrada());
            comando.setBytes(8, registro.dekNonce());

            int linhas = comando.executeUpdate();
            if (linhas != 1) {
                throw new SQLException(
                        "Falha ao inserir material de chave: " + linhas + " linha(s) afetada(s).");
            }
        }
    }

    public Optional<RegistroChaveUsuario> buscarPorUsuario(Connection conexao, long usuarioId)
            throws SQLException {
        String sql = "SELECT usuario_id, versao, kdf_salt, kdf_memoria_kb, kdf_iteracoes, "
                + "kdf_paralelismo, dek_cifrada, dek_nonce "
                + "FROM chaves_usuario WHERE usuario_id = ?";

        try (PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, usuarioId);
            try (ResultSet resultado = comando.executeQuery()) {
                if (!resultado.next()) {
                    return Optional.empty();
                }
                return Optional.of(new RegistroChaveUsuario(
                        resultado.getLong("usuario_id"),
                        resultado.getInt("versao"),
                        resultado.getBytes("kdf_salt"),
                        resultado.getInt("kdf_memoria_kb"),
                        resultado.getInt("kdf_iteracoes"),
                        resultado.getInt("kdf_paralelismo"),
                        resultado.getBytes("dek_cifrada"),
                        resultado.getBytes("dek_nonce")));
            }
        }
    }

    public boolean atualizar(Connection conexao, RegistroChaveUsuario registro) throws SQLException {
        String sql = "UPDATE chaves_usuario SET versao = ?, kdf_salt = ?, kdf_memoria_kb = ?, "
                + "kdf_iteracoes = ?, kdf_paralelismo = ?, dek_cifrada = ?, dek_nonce = ?, "
                + "atualizado_em = CURRENT_TIMESTAMP WHERE usuario_id = ?";

        try (PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setInt(1, registro.versao());
            comando.setBytes(2, registro.kdfSalt());
            comando.setInt(3, registro.kdfMemoriaKb());
            comando.setInt(4, registro.kdfIteracoes());
            comando.setInt(5, registro.kdfParalelismo());
            comando.setBytes(6, registro.dekCifrada());
            comando.setBytes(7, registro.dekNonce());
            comando.setLong(8, registro.usuarioId());
            return comando.executeUpdate() > 0;
        }
    }
}

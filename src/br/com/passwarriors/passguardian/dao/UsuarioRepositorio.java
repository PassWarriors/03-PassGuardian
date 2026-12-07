package br.com.passwarriors.passguardian.dao;

import java.sql.SQLException;

import br.com.passwarriors.passguardian.modelo.Usuario;

/**
 * Contrato de persistência do perfil local.
 *
 * <p>Pode ser implementado pelo MySQL ou pelo arquivo {@code Senhas.txt}.</p>
 */
public interface UsuarioRepositorio {

    boolean adicionar(Usuario usuario) throws SQLException;

    Usuario buscarPorEmail(String email) throws SQLException;
}

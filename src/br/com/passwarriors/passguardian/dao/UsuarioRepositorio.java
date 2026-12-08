package br.com.passwarriors.passguardian.dao;

import java.sql.SQLException;
import java.util.List;

import br.com.passwarriors.passguardian.modelo.Usuario;

/**
 * Contrato de persistência do perfil local.
 *
 * <p>Pode ser implementado pelo MySQL ou pelo arquivo {@code Senhas.txt}.</p>
 */
public interface UsuarioRepositorio {

    boolean adicionar(Usuario usuario) throws SQLException;

    Usuario buscarPorEmail(String email) throws SQLException;

    /**
     * Lista os perfis existentes no armazenamento atual.
     *
     * <p>É usado no modo arquivo para reaproveitar o perfil já criado em
     * vez de pedir um novo nome de usuário a cada abertura.</p>
     */
    List<Usuario> listarUsuarios() throws SQLException;
}

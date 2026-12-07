package br.com.passwarriors.passguardian.dao;

import java.sql.SQLException;
import java.util.List;

import br.com.passwarriors.passguardian.modelo.Senha;

/**
 * Contrato de persistência das senhas.
 *
 * <p>Pode ser implementado pelo MySQL ou pelo arquivo {@code Senhas.txt}.</p>
 */
public interface SenhaRepositorio {

    boolean adicionar(Senha senha) throws SQLException;

    List<Senha> listarPorUsuario(int usuarioId) throws SQLException;

    List<Senha> buscarPorServico(int usuarioId, String termo) throws SQLException;

    Senha buscarPorId(int id, int usuarioId) throws SQLException;

    boolean atualizar(Senha senha) throws SQLException;

    boolean excluir(int id, int usuarioId) throws SQLException;
}

package br.com.passwarriors.passguardian.controller;

import br.com.passwarriors.passguardian.integration.hibp.ResultadoHibp;
import br.com.passwarriors.passguardian.model.Credencial;
import br.com.passwarriors.passguardian.service.CredencialService;
import br.com.passwarriors.passguardian.service.SessaoUsuario;

import java.util.List;

/**
 * Coordena as operações de credenciais entre a UI e o serviço.
 *
 * <p>A senha em claro só transita pelos métodos de criação, atualização,
 * revelação e verificação HIBP. A UI não acessa a chave de dados.</p>
 */
public class CredencialController {

    private final CredencialService credencialService;

    public CredencialController(CredencialService credencialService) {
        this.credencialService = credencialService;
    }

    public List<Credencial> listarPorCofre(SessaoUsuario sessao, long cofreId) {
        return credencialService.listarPorCofre(sessao, cofreId);
    }

    public List<Credencial> listarPorUsuario(SessaoUsuario sessao) {
        return credencialService.listarPorUsuario(sessao);
    }

    public Credencial buscar(SessaoUsuario sessao, long id) {
        return credencialService.buscar(sessao, id);
    }

    public Credencial criar(SessaoUsuario sessao, long cofreId, Long categoriaId,
                            String titulo, String login, String senha,
                            String url, String observacoes) {
        return credencialService.criar(
                sessao, cofreId, categoriaId, titulo, login, senha, url, observacoes);
    }

    public Credencial atualizar(SessaoUsuario sessao, long id, long cofreId, Long categoriaId,
                                String titulo, String login, String novaSenha,
                                String url, String observacoes) {
        return credencialService.atualizar(
                sessao, id, cofreId, categoriaId, titulo, login, novaSenha, url, observacoes);
    }

    public void excluir(SessaoUsuario sessao, long id) {
        credencialService.excluir(sessao, id);
    }

    public String revelarSenha(SessaoUsuario sessao, long id) {
        return credencialService.revelarSenha(sessao, id);
    }

    public ResultadoHibp verificarVazamento(SessaoUsuario sessao, long id) {
        return credencialService.verificarVazamento(sessao, id);
    }
}

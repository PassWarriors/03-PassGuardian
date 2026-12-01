package br.com.passwarriors.passguardian.controller;

import br.com.passwarriors.passguardian.model.Cofre;
import br.com.passwarriors.passguardian.service.CofreService;
import br.com.passwarriors.passguardian.service.SessaoUsuario;

import java.util.List;

/**
 * Coordena as operações de cofres entre a UI e o serviço.
 */
public class CofreController {

    private final CofreService cofreService;

    public CofreController(CofreService cofreService) {
        this.cofreService = cofreService;
    }

    public List<Cofre> listar(SessaoUsuario sessao) {
        return cofreService.listar(sessao);
    }

    public Cofre criar(SessaoUsuario sessao, String nome) {
        return cofreService.criar(sessao, nome);
    }

    public Cofre renomear(SessaoUsuario sessao, long id, String novoNome) {
        return cofreService.renomear(sessao, id, novoNome);
    }

    public void excluir(SessaoUsuario sessao, long id) {
        cofreService.excluir(sessao, id);
    }
}

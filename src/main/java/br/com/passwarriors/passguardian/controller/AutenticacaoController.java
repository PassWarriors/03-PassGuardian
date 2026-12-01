package br.com.passwarriors.passguardian.controller;

import br.com.passwarriors.passguardian.service.AutenticacaoService;
import br.com.passwarriors.passguardian.service.SessaoUsuario;

/**
 * Coordena os casos de uso de autenticação com a interface.
 */
public class AutenticacaoController {

    private final AutenticacaoService autenticacaoService;

    public AutenticacaoController(AutenticacaoService autenticacaoService) {
        this.autenticacaoService = autenticacaoService;
    }

    public SessaoUsuario cadastrar(String nome, String email, String senha) {
        return autenticacaoService.cadastrar(nome, email, senha);
    }

    public SessaoUsuario entrar(String email, String senha) {
        return autenticacaoService.autenticar(email, senha);
    }

    public void alterarSenha(SessaoUsuario sessao, String senhaAtual, String novaSenha) {
        autenticacaoService.alterarSenha(sessao, senhaAtual, novaSenha);
    }

    public void sair(SessaoUsuario sessao) {
        autenticacaoService.encerrar(sessao);
    }
}

package br.com.passwarriors.passguardian.controller;

import br.com.passwarriors.passguardian.security.password.AnaliseSenha;
import br.com.passwarriors.passguardian.security.password.OpcoesGeracaoSenha;
import br.com.passwarriors.passguardian.security.password.SenhaGerada;
import br.com.passwarriors.passguardian.service.FerramentasSenhaService;

/**
 * Coordena as ferramentas de análise e geração de senhas entre a interface
 * e o serviço de segurança.
 */
public class FerramentasSenhaController {

    private final FerramentasSenhaService service;

    public FerramentasSenhaController(FerramentasSenhaService service) {
        this.service = service;
    }

    public AnaliseSenha analisar(String senha) {
        return service.analisar(senha);
    }

    public SenhaGerada gerar(OpcoesGeracaoSenha opcoes) {
        return service.gerar(opcoes);
    }
}

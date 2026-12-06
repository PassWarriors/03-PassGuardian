package br.com.passwarriors.passguardian.service;

import br.com.passwarriors.passguardian.security.password.AnalisadorSenha;
import br.com.passwarriors.passguardian.security.password.AnaliseSenha;
import br.com.passwarriors.passguardian.security.password.GeradorSenha;
import br.com.passwarriors.passguardian.security.password.OpcoesGeracaoSenha;
import br.com.passwarriors.passguardian.security.password.SenhaGerada;

/**
 * Casos de uso das ferramentas de senha.
 *
 * <p>A análise e a geração são funções de segurança independentes de
 * persistência. A interface recebe apenas o resultado já calculado; a senha
 * em claro transita somente durante a operação solicitada.</p>
 */
public class FerramentasSenhaService {

    private final AnalisadorSenha analisador;
    private final GeradorSenha gerador;

    public FerramentasSenhaService() {
        this(new AnalisadorSenha(), new GeradorSenha());
    }

    public FerramentasSenhaService(AnalisadorSenha analisador, GeradorSenha gerador) {
        if (analisador == null || gerador == null) {
            throw new IllegalArgumentException("Analisador e gerador são obrigatórios.");
        }
        this.analisador = analisador;
        this.gerador = gerador;
    }

    public AnaliseSenha analisar(String senha) {
        return analisador.analisar(senha);
    }

    public SenhaGerada gerar(OpcoesGeracaoSenha opcoes) {
        return gerador.gerar(opcoes);
    }
}

package br.com.passwarriors.passguardian.ui.console;

import br.com.passwarriors.passguardian.controller.AutenticacaoController;
import br.com.passwarriors.passguardian.controller.CategoriaController;
import br.com.passwarriors.passguardian.controller.CofreController;
import br.com.passwarriors.passguardian.controller.CredencialController;
import br.com.passwarriors.passguardian.controller.FerramentasSenhaController;
import br.com.passwarriors.passguardian.service.SessaoUsuario;

/**
 * Dependências compartilhadas pelas telas autenticadas.
 */
public record ContextoConsole(Terminal terminal,
                              EntradaConsole entrada,
                              ConsoleView view,
                              AutenticacaoController autenticacao,
                              CofreController cofres,
                              CategoriaController categorias,
                              CredencialController credenciais,
                              FerramentasSenhaController ferramentas,
                              SessaoUsuario sessao) {
}

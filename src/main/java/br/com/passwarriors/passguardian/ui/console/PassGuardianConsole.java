package br.com.passwarriors.passguardian.ui.console;

import br.com.passwarriors.passguardian.controller.AutenticacaoController;
import br.com.passwarriors.passguardian.controller.CategoriaController;
import br.com.passwarriors.passguardian.controller.CofreController;
import br.com.passwarriors.passguardian.controller.CredencialController;
import br.com.passwarriors.passguardian.controller.FerramentasSenhaController;
import br.com.passwarriors.passguardian.security.password.AnaliseSenha;
import br.com.passwarriors.passguardian.service.ServiceException;
import br.com.passwarriors.passguardian.service.SessaoUsuario;

import java.util.List;

/**
 * Fluxo principal da interface de terminal.
 *
 * <p>Concentra a inicialização da sessão, autenticação, cadastro e a transição
 * para o dashboard. As telas autenticadas ficam nos menus especializados.</p>
 */
public final class PassGuardianConsole {

    private static final List<String> CATEGORIAS_PADRAO = List.of(
            "Redes sociais", "E-mail", "Bancos", "Compras", "Outros");

    private final Terminal terminal;
    private final EntradaConsole entrada;
    private final ConsoleView view;
    private final AutenticacaoController autenticacao;
    private final CofreController cofres;
    private final CategoriaController categorias;
    private final CredencialController credenciais;
    private final FerramentasSenhaController ferramentas;

    public PassGuardianConsole(Terminal terminal,
                               EntradaConsole entrada,
                               ConsoleView view,
                               AutenticacaoController autenticacao,
                               CofreController cofres,
                               CategoriaController categorias,
                               CredencialController credenciais,
                               FerramentasSenhaController ferramentas) {
        this.terminal = terminal;
        this.entrada = entrada;
        this.view = view;
        this.autenticacao = autenticacao;
        this.cofres = cofres;
        this.categorias = categorias;
        this.credenciais = credenciais;
        this.ferramentas = ferramentas;
    }

    public void executar() {
        try {
            while (true) {
                terminal.limparTela();
                view.bannerInicial();
                int opcao = telaInicial();
                if (opcao == 0) {
                    view.despedida();
                    return;
                }
                if (opcao == 3) {
                    view.ajuda();
                    entrada.pausar();
                    continue;
                }

                SessaoUsuario sessao = opcao == 1 ? entrar() : cadastrar();
                if (sessao == null) {
                    continue;
                }

                try {
                    ContextoConsole contexto = new ContextoConsole(
                            terminal, entrada, view, autenticacao, cofres,
                            categorias, credenciais, ferramentas, sessao);
                    new MenuPrincipalConsole(contexto).executar();
                } finally {
                    autenticacao.sair(sessao);
                }
            }
        } catch (EntradaEncerradaException excecao) {
            view.despedida();
        }
    }

    private int telaInicial() {
        terminal.imprimirln(terminal.opcao(1, "Acessar minha conta"));
        terminal.imprimirln(terminal.opcao(2, "Criar uma conta"));
        terminal.imprimirln(terminal.opcao(3, "Ajuda"));
        terminal.imprimirln(terminal.opcao(0, "Encerrar"));
        terminal.linhaEmBranco();
        return entrada.lerOpcao(0, 3);
    }

    private SessaoUsuario entrar() {
        terminal.limparTela();
        terminal.tituloSecao("ACESSAR MINHA CONTA");
        try {
            String email = entrada.lerLinhaObrigatoria("E-mail: ", "e-mail");
            String senha = entrada.lerSenhaObrigatoria("Senha mestra: ");
            SessaoUsuario sessao = autenticacao.entrar(email, senha);
            terminal.sucesso("Bem-vindo(a), " + sessao.getUsuario().getNome() + "!");
            entrada.pausar();
            return sessao;
        } catch (ServiceException excecao) {
            terminal.erro(excecao.getMessage());
            entrada.pausar();
            return null;
        } catch (IllegalArgumentException excecao) {
            terminal.erro(excecao.getMessage());
            entrada.pausar();
            return null;
        }
    }

    private SessaoUsuario cadastrar() {
        terminal.limparTela();
        terminal.tituloSecao("CRIAR UMA CONTA");
        try {
            String nome = entrada.lerLinhaObrigatoria("Nome: ", "nome");
            String email = entrada.lerLinhaObrigatoria("E-mail: ", "e-mail");

            while (true) {
                String senha = entrada.lerSenha("Senha mestra: ");
                if (senha.isEmpty()) {
                    if (entrada.confirmar("Cancelar o cadastro?")) {
                        return null;
                    }
                    continue;
                }
                if (senha.length() < 8) {
                    terminal.erro("A senha mestra deve ter pelo menos 8 caracteres.");
                    continue;
                }

                AnaliseSenha analise = ferramentas.analisar(senha);
                view.relatorioAnalise(analise);
                if (analise.isFraca()
                        && !entrada.confirmar("A senha mestra é fraca. Continuar mesmo assim?")) {
                    continue;
                }

                String confirmacao = entrada.lerSenha("Confirme a senha mestra: ");
                if (!senha.equals(confirmacao)) {
                    terminal.erro("As senhas não coincidem. Tente novamente.");
                    continue;
                }

                SessaoUsuario sessao = autenticacao.cadastrar(nome, email, senha);
                prepararEstruturaInicial(sessao);
                terminal.sucesso("Conta criada com sucesso. Bem-vindo(a), "
                        + sessao.getUsuario().getNome() + "!");
                entrada.pausar();
                return sessao;
            }
        } catch (ServiceException excecao) {
            terminal.erro(excecao.getMessage());
            entrada.pausar();
            return null;
        } catch (IllegalArgumentException excecao) {
            terminal.erro(excecao.getMessage());
            entrada.pausar();
            return null;
        }
    }

    /**
     * Cria a estrutura inicial apenas no cadastro da conta. Categorias e
     * cofres excluídos posteriormente não são recriados automaticamente.
     */
    private void prepararEstruturaInicial(SessaoUsuario sessao) {
        try {
            for (String nome : CATEGORIAS_PADRAO) {
                try {
                    categorias.criar(sessao, nome);
                } catch (ServiceException excecao) {
                    // Uma falha isolada não impede o uso da conta.
                }
            }
            cofres.criar(sessao, "Pessoal");
        } catch (ServiceException excecao) {
            terminal.atencao("Não foi possível preparar a estrutura inicial da conta.");
            terminal.imprimirln(terminal.suave(
                    "A conta continua utilizável; crie cofres e categorias pelos menus."));
            entrada.pausar();
        }
    }
}

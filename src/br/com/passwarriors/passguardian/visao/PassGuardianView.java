package br.com.passwarriors.passguardian.visao;

import java.io.Console;
import java.security.GeneralSecurityException;
import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

import br.com.passwarriors.passguardian.controle.PassGuardianController;
import br.com.passwarriors.passguardian.modelo.Senha;

/**
 * Interface de terminal do PassGuardian.
 *
 * <p>Quando executada em um terminal real, a senha é lida com
 * Console.readPassword() e não aparece na tela. Em ambientes sem Console,
 * a leitura usa Scanner e a senha fica visível.</p>
 */
public class PassGuardianView {

    private final Scanner scanner;
    private final Console console;

    private PassGuardianController controller;
    private boolean fimDaEntrada;

    public PassGuardianView(Scanner scanner) {
        this.scanner = scanner;
        this.console = System.console();
    }

    public void setController(PassGuardianController controller) {
        this.controller = controller;
    }

    public void iniciar() {
        if (controller == null) {
            throw new IllegalStateException("Controlador não configurado.");
        }

        mostrarInicializacao();
        System.out.println();
        System.out.println("Perfil local: " + controller.getNomeUsuario());

        menuSenhas();
        mostrarEncerramento();
    }

    /**
     * Pergunta se o usuário quer tentar conectar ao MySQL.
     */
    public boolean confirmarConexaoSgbd() {
        System.out.println();
        return confirmar("Deseja conectar ao MySQL? (s/n): ");
    }

    /**
     * Mostra o diagnóstico do MySQL e pergunta se pode criar o que falta.
     */
    public boolean confirmarCriacaoArmazenamento(String mensagem) {
        System.out.println();
        System.out.println(mensagem);
        return confirmar("Deseja criar ou ajustar agora? (s/n): ");
    }

    /**
     * Pede o nome de usuário usado para identificar o perfil local quando
     * o modo {@code Senhas.txt} é escolhido.
     */
    public String perguntarNomeUsuario(String mensagem, String valorPadrao) {
        System.out.println();
        String valor = lerTexto(mensagem + " [" + valorPadrao + "]: ");
        return valor.trim().isEmpty() ? valorPadrao : valor;
    }

    private void mostrarInicializacao() {
        System.out.println("================================");
        System.out.println("          PASSGUARDIAN          ");
        System.out.println("================================");
    }

    private void menuSenhas() {
        int opcao;

        do {
            System.out.println();
            System.out.println("=== SENHAS ===");
            System.out.println("Perfil: " + controller.getNomeUsuario());
            System.out.println("1 - Adicionar senha");
            System.out.println("2 - Listar senhas");
            System.out.println("3 - Pesquisar senha");
            System.out.println("4 - Alterar senha");
            System.out.println("5 - Excluir senha");
            System.out.println("6 - Mostrar senha");
            System.out.println("7 - Encerrar");

            opcao = selecionarOpcao();

            if (fimDaEntrada) {
                return;
            }

            switch (opcao) {
                case 1:
                    executarAdicionarSenha();
                    break;
                case 2:
                    executarListagem();
                    break;
                case 3:
                    executarPesquisa();
                    break;
                case 4:
                    executarAtualizacao();
                    break;
                case 5:
                    executarExclusao();
                    break;
                case 6:
                    executarRevelacao();
                    break;
                case 7:
                    return;
                default:
                    mostrarMensagem("Opção inválida!");
                    break;
            }

        } while (true);
    }

    private void executarAdicionarSenha() {
        System.out.println();
        System.out.println("=== NOVA SENHA ===");

        String servico = lerTexto("Serviço: ");
        String login = lerTexto("Login/E-mail: ");
        String senha = lerSenha("Senha: ");
        String observacoes = lerTexto("Observações (opcional): ");

        try {
            if (controller.adicionarSenha(servico, login, senha, observacoes)) {
                mostrarMensagem("Senha adicionada com sucesso!");
            } else {
                mostrarMensagem("Não foi possível adicionar a senha.");
            }
        } catch (IllegalArgumentException e) {
            mostrarMensagem(e.getMessage());
        } catch (SQLException | GeneralSecurityException e) {
            mostrarMensagem("Erro ao adicionar senha: " + e.getMessage());
        }
    }

    private void executarListagem() {
        try {
            mostrarSenhas(controller.listarSenhas());
        } catch (SQLException e) {
            mostrarMensagem("Erro ao listar senhas: " + e.getMessage());
        }
    }

    private void executarPesquisa() {
        System.out.println();
        System.out.println("=== PESQUISAR SENHA ===");

        String termo = lerTexto("Serviço (ou parte do nome): ");

        try {
            mostrarSenhas(controller.pesquisarSenhas(termo));
        } catch (SQLException e) {
            mostrarMensagem("Erro ao pesquisar senhas: " + e.getMessage());
        }
    }

    private void executarAtualizacao() {
        System.out.println();
        System.out.println("=== ALTERAR SENHA ===");

        int id = lerId("ID da senha: ");

        if (fimDaEntrada) {
            return;
        }

        try {
            Senha senhaAtual = controller.buscarSenha(id);

            if (senhaAtual == null) {
                mostrarMensagem("Senha não encontrada!");
                return;
            }

            System.out.println("Serviço atual: " + senhaAtual.getServico());
            System.out.println("Login atual: " + senhaAtual.getLogin());
            System.out.println("Deixe em branco para manter o valor atual.");

            String servico = lerTexto("Novo serviço: ");
            String login = lerTexto("Novo login: ");
            String senha = lerSenha("Nova senha: ");
            String observacoes = lerTexto("Novas observações: ");

            if (controller.atualizarSenha(id, servico, login, senha, observacoes)) {
                mostrarMensagem("Senha alterada com sucesso!");
            } else {
                mostrarMensagem("Não foi possível alterar a senha.");
            }
        } catch (IllegalArgumentException e) {
            mostrarMensagem(e.getMessage());
        } catch (SQLException | GeneralSecurityException e) {
            mostrarMensagem("Erro ao alterar senha: " + e.getMessage());
        }
    }

    private void executarExclusao() {
        System.out.println();
        System.out.println("=== EXCLUIR SENHA ===");

        int id = lerId("ID da senha: ");

        if (fimDaEntrada) {
            return;
        }

        try {
            Senha senha = controller.buscarSenha(id);

            if (senha == null) {
                mostrarMensagem("Senha não encontrada!");
                return;
            }

            System.out.println("Serviço: " + senha.getServico());
            System.out.println("Login: " + senha.getLogin());

            if (!confirmar("Confirma a exclusão? (s/n): ")) {
                mostrarMensagem("Exclusão cancelada.");
                return;
            }

            if (controller.excluirSenha(id)) {
                mostrarMensagem("Senha excluída com sucesso!");
            } else {
                mostrarMensagem("Não foi possível excluir a senha.");
            }
        } catch (SQLException e) {
            mostrarMensagem("Erro ao excluir senha: " + e.getMessage());
        }
    }

    private void executarRevelacao() {
        System.out.println();
        System.out.println("=== MOSTRAR SENHA ===");

        int id = lerId("ID da senha: ");

        if (fimDaEntrada) {
            return;
        }

        try {
            String senha = controller.revelarSenha(id);
            System.out.println("Senha: " + senha);
            pausar();
        } catch (IllegalArgumentException e) {
            mostrarMensagem(e.getMessage());
        } catch (SQLException | GeneralSecurityException e) {
            mostrarMensagem("Erro ao revelar senha: " + e.getMessage());
        }
    }

    private void mostrarSenhas(List<Senha> senhas) {
        if (senhas.isEmpty()) {
            mostrarMensagem("Nenhuma senha cadastrada!");
            return;
        }

        System.out.println();
        System.out.println("=== SENHAS ===");

        for (Senha senha : senhas) {
            System.out.println("ID: " + senha.getId());
            System.out.println("Serviço: " + senha.getServico());
            System.out.println("Login: " + senha.getLogin());
            System.out.println("Senha: ********");

            if (senha.getObservacoes() != null && !senha.getObservacoes().trim().isEmpty()) {
                System.out.println("Observações: " + senha.getObservacoes());
            }

            System.out.println("---------------------------------");
        }
    }

    private void mostrarEncerramento() {
        System.out.println();
        System.out.println("Encerrando o PassGuardian...");
        System.out.println("Até a próxima!");
    }

    private String lerTexto(String rotulo) {
        String valor = lerLinha(rotulo);
        return valor == null ? "" : valor.trim();
    }

    private String lerLinha(String rotulo) {
        if (console != null) {
            String valor = console.readLine(rotulo);
            return valor == null ? "" : valor;
        }

        System.out.print(rotulo);

        if (scanner.hasNextLine()) {
            return scanner.nextLine();
        }

        fimDaEntrada = true;
        return "";
    }

    private String lerSenha(String rotulo) {
        if (console != null) {
            char[] senha = console.readPassword(rotulo);
            return senha == null ? "" : new String(senha);
        }

        System.out.print(rotulo);

        if (scanner.hasNextLine()) {
            return scanner.nextLine();
        }

        fimDaEntrada = true;
        return "";
    }

    private int lerId(String rotulo) {
        while (!fimDaEntrada) {
            String valor = lerTexto(rotulo);

            try {
                return Integer.parseInt(valor);
            } catch (NumberFormatException e) {
                mostrarMensagem("Digite um ID válido!");
            }
        }

        return -1;
    }

    private int selecionarOpcao() {
        String valor = lerTexto("Escolha uma opção: ");

        try {
            return Integer.parseInt(valor);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private boolean confirmar(String rotulo) {
        String resposta = lerTexto(rotulo);
        return resposta.equalsIgnoreCase("s") || resposta.equalsIgnoreCase("sim");
    }

    private void pausar() {
        lerLinha("Pressione Enter para continuar...");
    }

    private void mostrarMensagem(String mensagem) {
        System.out.println(mensagem);
    }
}

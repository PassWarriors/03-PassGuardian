package br.com.passwarriors.passguardian.visao;

import java.io.Console;
import java.security.GeneralSecurityException;
import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

import br.com.passwarriors.passguardian.controle.PassGuardianController;
import br.com.passwarriors.passguardian.modelo.Credencial;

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
        mostrarInicializacao();

        int opcao;

        do {
            mostrarMenuPrincipal();
            opcao = selecionarOpcao();

            if (fimDaEntrada) {
                mostrarEncerramento();
                return;
            }

            switch (opcao) {
                case 1 -> executarCadastro();
                case 2 -> executarLogin();
                case 3 -> {
                    mostrarEncerramento();
                    return;
                }
                default -> mostrarMensagem("Opção inválida!");
            }

        } while (true);
    }

    public boolean confirmarCriacaoBanco() {
        System.out.println();
        System.out.println("O banco de dados do PassGuardian não existe.");
        return confirmar("Deseja criá-lo agora? (s/n): ");
    }

    public boolean confirmarCriacaoTabelas() {
        System.out.println();
        System.out.println("As tabelas do PassGuardian não existem.");
        return confirmar("Deseja criá-las agora? (s/n): ");
    }

    private void mostrarInicializacao() {
        System.out.println("================================");
        System.out.println("          PASSGUARDIAN          ");
        System.out.println("================================");
    }

    private void mostrarMenuPrincipal() {
        System.out.println();
        System.out.println("1 - Criar conta");
        System.out.println("2 - Entrar");
        System.out.println("3 - Sair");
    }

    private void executarCadastro() {
        System.out.println();
        System.out.println("=== CRIAR CONTA ===");

        String nome = lerTexto("Nome: ");
        String email = lerTexto("E-mail: ");
        String senha = lerSenha("Senha mestra: ");
        String confirmacao = lerSenha("Confirme a senha mestra: ");

        if (!senha.equals(confirmacao)) {
            mostrarMensagem("As senhas não coincidem!");
            return;
        }

        try {
            if (controller.cadastrarUsuario(nome, email, senha)) {
                mostrarMensagem("Conta criada com sucesso! Agora faça login.");
            } else {
                mostrarMensagem("Não foi possível criar a conta.");
            }
        } catch (IllegalArgumentException e) {
            mostrarMensagem(e.getMessage());
        } catch (SQLException | GeneralSecurityException e) {
            mostrarMensagem("Erro ao criar conta: " + e.getMessage());
        }
    }

    private void executarLogin() {
        System.out.println();
        System.out.println("=== ENTRAR ===");

        String email = lerTexto("E-mail: ");
        String senha = lerSenha("Senha mestra: ");

        try {
            if (controller.login(email, senha)) {
                mostrarMensagem("Bem-vindo(a), " + controller.getNomeUsuario() + "!");
                menuLogado();
                controller.logout();
                mostrarMensagem("Sessão encerrada.");
            } else {
                mostrarMensagem("E-mail ou senha inválidos!");
            }
        } catch (SQLException | GeneralSecurityException e) {
            mostrarMensagem("Erro ao entrar: " + e.getMessage());
        }
    }

    private void menuLogado() {
        int opcao;

        do {
            System.out.println();
            System.out.println("=== MENU PRINCIPAL ===");
            System.out.println("Usuário: " + controller.getNomeUsuario());
            System.out.println("1 - Adicionar credencial");
            System.out.println("2 - Listar credenciais");
            System.out.println("3 - Pesquisar credencial");
            System.out.println("4 - Alterar credencial");
            System.out.println("5 - Excluir credencial");
            System.out.println("6 - Mostrar senha");
            System.out.println("7 - Sair da conta");

            opcao = selecionarOpcao();

            if (fimDaEntrada) {
                return;
            }

            switch (opcao) {
                case 1 -> executarAdicionarCredencial();
                case 2 -> executarListagem();
                case 3 -> executarPesquisa();
                case 4 -> executarAtualizacao();
                case 5 -> executarExclusao();
                case 6 -> executarRevelacao();
                case 7 -> {
                    return;
                }
                default -> mostrarMensagem("Opção inválida!");
            }

        } while (true);
    }

    private void executarAdicionarCredencial() {
        System.out.println();
        System.out.println("=== NOVA CREDENCIAL ===");

        String servico = lerTexto("Serviço: ");
        String login = lerTexto("Login/E-mail: ");
        String senha = lerSenha("Senha: ");
        String observacoes = lerTexto("Observações (opcional): ");

        try {
            if (controller.adicionarCredencial(servico, login, senha, observacoes)) {
                mostrarMensagem("Credencial adicionada com sucesso!");
            } else {
                mostrarMensagem("Não foi possível adicionar a credencial.");
            }
        } catch (IllegalArgumentException e) {
            mostrarMensagem(e.getMessage());
        } catch (SQLException | GeneralSecurityException e) {
            mostrarMensagem("Erro ao adicionar credencial: " + e.getMessage());
        }
    }

    private void executarListagem() {
        try {
            mostrarCredenciais(controller.listarCredenciais());
        } catch (SQLException e) {
            mostrarMensagem("Erro ao listar credenciais: " + e.getMessage());
        }
    }

    private void executarPesquisa() {
        System.out.println();
        System.out.println("=== PESQUISAR CREDENCIAL ===");

        String termo = lerTexto("Serviço (ou parte do nome): ");

        try {
            mostrarCredenciais(controller.pesquisarCredenciais(termo));
        } catch (SQLException e) {
            mostrarMensagem("Erro ao pesquisar credenciais: " + e.getMessage());
        }
    }

    private void executarAtualizacao() {
        System.out.println();
        System.out.println("=== ALTERAR CREDENCIAL ===");

        int id = lerId("ID da credencial: ");

        if (fimDaEntrada) {
            return;
        }

        try {
            Credencial credencial = controller.buscarCredencial(id);

            if (credencial == null) {
                mostrarMensagem("Credencial não encontrada!");
                return;
            }

            System.out.println("Serviço atual: " + credencial.getServico());
            System.out.println("Login atual: " + credencial.getLogin());
            System.out.println("Deixe em branco para manter o valor atual.");

            String servico = lerTexto("Novo serviço: ");
            String login = lerTexto("Novo login: ");
            String senha = lerSenha("Nova senha: ");
            String observacoes = lerTexto("Novas observações: ");

            if (controller.atualizarCredencial(id, servico, login, senha, observacoes)) {
                mostrarMensagem("Credencial alterada com sucesso!");
            } else {
                mostrarMensagem("Não foi possível alterar a credencial.");
            }
        } catch (IllegalArgumentException e) {
            mostrarMensagem(e.getMessage());
        } catch (SQLException | GeneralSecurityException e) {
            mostrarMensagem("Erro ao alterar credencial: " + e.getMessage());
        }
    }

    private void executarExclusao() {
        System.out.println();
        System.out.println("=== EXCLUIR CREDENCIAL ===");

        int id = lerId("ID da credencial: ");

        if (fimDaEntrada) {
            return;
        }

        try {
            Credencial credencial = controller.buscarCredencial(id);

            if (credencial == null) {
                mostrarMensagem("Credencial não encontrada!");
                return;
            }

            System.out.println("Serviço: " + credencial.getServico());
            System.out.println("Login: " + credencial.getLogin());

            if (!confirmar("Confirma a exclusão? (s/n): ")) {
                mostrarMensagem("Exclusão cancelada.");
                return;
            }

            if (controller.excluirCredencial(id)) {
                mostrarMensagem("Credencial excluída com sucesso!");
            } else {
                mostrarMensagem("Não foi possível excluir a credencial.");
            }
        } catch (SQLException e) {
            mostrarMensagem("Erro ao excluir credencial: " + e.getMessage());
        }
    }

    private void executarRevelacao() {
        System.out.println();
        System.out.println("=== MOSTRAR SENHA ===");

        int id = lerId("ID da credencial: ");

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

    private void mostrarCredenciais(List<Credencial> credenciais) {
        if (credenciais.isEmpty()) {
            mostrarMensagem("Nenhuma credencial cadastrada!");
            return;
        }

        System.out.println();
        System.out.println("=== CREDENCIAIS ===");

        for (Credencial credencial : credenciais) {
            System.out.println("ID: " + credencial.getId());
            System.out.println("Serviço: " + credencial.getServico());
            System.out.println("Login: " + credencial.getLogin());
            System.out.println("Senha: ********");

            if (credencial.getObservacoes() != null && !credencial.getObservacoes().isBlank()) {
                System.out.println("Observações: " + credencial.getObservacoes());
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

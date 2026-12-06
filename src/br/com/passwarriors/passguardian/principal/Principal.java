package br.com.passwarriors.passguardian.principal;

import java.sql.SQLException;
import java.util.Scanner;

import br.com.passwarriors.passguardian.conexao.Conexao;
import br.com.passwarriors.passguardian.conexao.InicializadorBanco;
import br.com.passwarriors.passguardian.controle.PassGuardianController;
import br.com.passwarriors.passguardian.dao.CredencialDAO;
import br.com.passwarriors.passguardian.dao.UsuarioDAO;
import br.com.passwarriors.passguardian.visao.PassGuardianView;

/**
 * Ponto de entrada do PassGuardian.
 */
public class Principal {

    public static void main(String[] args) {
        Conexao conexao = new Conexao();
        InicializadorBanco inicializador = new InicializadorBanco(conexao);
        Scanner scanner = new Scanner(System.in);
        PassGuardianView view = new PassGuardianView(scanner);

        try {
            if (!inicializador.bancoExiste()) {
                boolean autorizacao = view.confirmarCriacaoBanco();

                if (!inicializador.prepararBanco(autorizacao)) {
                    System.out.println("Inicialização interrompida.");
                    return;
                }
            }

            if (!inicializador.tabelasExistem()) {
                boolean autorizacao = view.confirmarCriacaoTabelas();

                if (!inicializador.prepararTabelas(autorizacao)) {
                    System.out.println("Inicialização interrompida.");
                    return;
                }
            }

            UsuarioDAO usuarioDAO = new UsuarioDAO(conexao);
            CredencialDAO credencialDAO = new CredencialDAO(conexao);
            PassGuardianController controller = new PassGuardianController(usuarioDAO, credencialDAO);

            view.setController(controller);
            view.iniciar();

        } catch (SQLException e) {
            System.out.println("Erro na inicialização: " + e.getMessage());
        } finally {
            scanner.close();
        }
    }
}

package br.com.passwarriors.passguardian.principal;

import java.security.GeneralSecurityException;
import java.sql.SQLException;
import java.util.Scanner;

import br.com.passwarriors.passguardian.conexao.Conexao;
import br.com.passwarriors.passguardian.controle.PassGuardianController;
import br.com.passwarriors.passguardian.persistencia.InicializacaoPersistencia;
import br.com.passwarriors.passguardian.visao.PassGuardianView;

/**
 * Ponto de entrada do PassGuardian no terminal.
 *
 * <p>O sistema abre diretamente no cofre usando a sessão local; não há
 * tela de login neste módulo. Se o MySQL não estiver disponível, o
 * programa passa a usar o arquivo {@code Senhas.txt}.</p>
 */
public class Principal {

    public static void main(String[] args) {
        Conexao conexao = new Conexao();
        Scanner scanner = new Scanner(System.in);
        PassGuardianView view = new PassGuardianView(scanner);
        PassGuardianController controller = null;

        try {
            InicializacaoPersistencia.Resultado armazenamento =
                    InicializacaoPersistencia.preparar(
                            conexao,
                            view::confirmarCriacaoArmazenamento
                    );

            if (armazenamento.aviso() != null) {
                System.out.println();
                System.out.println(armazenamento.aviso());
            }

            String modo = armazenamento.modo()
                    == InicializacaoPersistencia.Modo.MYSQL
                    ? "MySQL"
                    : "Senhas.txt";

            System.out.println("Armazenamento: " + modo);

            controller = new PassGuardianController(
                    armazenamento.usuarios(),
                    armazenamento.senhas()
            );
            controller.abrirSessaoLocal();

            view.setController(controller);
            view.iniciar();
        } catch (IllegalArgumentException e) {
            System.out.println("Não foi possível abrir o perfil local: " + e.getMessage());
        } catch (SQLException | GeneralSecurityException e) {
            System.out.println("Erro na inicialização: " + e.getMessage());
        } finally {
            if (controller != null) {
                controller.encerrarSessao();
            }
            scanner.close();
        }
    }
}

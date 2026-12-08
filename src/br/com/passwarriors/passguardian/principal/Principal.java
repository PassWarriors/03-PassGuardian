package br.com.passwarriors.passguardian.principal;

import java.security.GeneralSecurityException;
import java.sql.SQLException;
import java.util.Scanner;

import br.com.passwarriors.passguardian.conexao.Conexao;
import br.com.passwarriors.passguardian.controle.PassGuardianController;
import br.com.passwarriors.passguardian.controle.PerfilLocal;
import br.com.passwarriors.passguardian.persistencia.InicializacaoPersistencia;
import br.com.passwarriors.passguardian.visao.PassGuardianView;

/**
 * Ponto de entrada do PassGuardian no terminal.
 *
 * <p>O sistema abre diretamente no cofre usando a sessão local; não há
 * tela de login neste módulo. O programa pergunta se deve conectar ao
 * MySQL e, se a conexão não for feita, usa o arquivo {@code Senhas.txt}.
 * No modo arquivo, um perfil novo pede um nome de usuário local.</p>
 */
public class Principal {

    public static void main(String[] args) {
        Conexao conexao = new Conexao();
        Scanner scanner = new Scanner(System.in);
        PassGuardianView view = new PassGuardianView(scanner);
        PassGuardianController controller = null;

        try {
            boolean tentarMySQL = view.confirmarConexaoSgbd();

            InicializacaoPersistencia.Resultado armazenamento =
                    InicializacaoPersistencia.preparar(
                            conexao,
                            view::confirmarCriacaoArmazenamento,
                            tentarMySQL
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

            if (armazenamento.usarArquivo()) {
                PerfilLocal perfil = controller.selecionarPerfilLocal(
                        view::perguntarNomeUsuario);
                controller.abrirSessaoLocal(perfil);
            } else {
                controller.abrirSessaoLocal();
            }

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

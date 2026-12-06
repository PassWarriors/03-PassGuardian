package br.com.passwarriors.passguardian.util;

import br.com.passwarriors.passguardian.model.Categoria;
import br.com.passwarriors.passguardian.model.Cofre;
import br.com.passwarriors.passguardian.model.Credencial;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Filtro textual e por categoria/cofre usado pela listagem do cofre.
 *
 * <p>Não acessa banco nem altera os objetos recebidos. A busca ignora
 * diferenças entre letras maiúsculas e minúsculas e abrange título, login,
 * URL, categoria e cofre.</p>
 */
public final class CredencialFiltro {

    private CredencialFiltro() {
    }

    public static List<Credencial> filtrar(List<Credencial> credenciais,
                                           String termo,
                                           Long categoriaId,
                                           Long cofreId) {
        if (credenciais == null || credenciais.isEmpty()) {
            return List.of();
        }

        String busca = normalizar(termo);
        List<Credencial> resultado = new ArrayList<>();

        for (Credencial credencial : credenciais) {
            if (credencial == null) {
                continue;
            }
            if (categoriaId != null && !pertenceACategoria(credencial, categoriaId)) {
                continue;
            }
            if (cofreId != null && !pertenceACofre(credencial, cofreId)) {
                continue;
            }
            if (!busca.isEmpty() && !correspondeABusca(credencial, busca)) {
                continue;
            }
            resultado.add(credencial);
        }

        return List.copyOf(resultado);
    }

    private static boolean pertenceACategoria(Credencial credencial, long categoriaId) {
        Categoria categoria = credencial.getCategoria();
        return categoria != null && Objects.equals(categoria.getId(), categoriaId);
    }

    private static boolean pertenceACofre(Credencial credencial, long cofreId) {
        Cofre cofre = credencial.getCofre();
        return cofre != null && Objects.equals(cofre.getId(), cofreId);
    }

    private static boolean correspondeABusca(Credencial credencial, String busca) {
        if (contem(credencial.getTitulo(), busca)
                || contem(credencial.getLogin(), busca)
                || contem(credencial.getUrl(), busca)) {
            return true;
        }
        Categoria categoria = credencial.getCategoria();
        if (categoria != null && contem(categoria.getNome(), busca)) {
            return true;
        }
        Cofre cofre = credencial.getCofre();
        return cofre != null && contem(cofre.getNome(), busca);
    }

    private static boolean contem(String valor, String busca) {
        return valor != null && valor.toLowerCase(Locale.ROOT).contains(busca);
    }

    private static String normalizar(String valor) {
        return valor == null ? "" : valor.strip().toLowerCase(Locale.ROOT);
    }
}

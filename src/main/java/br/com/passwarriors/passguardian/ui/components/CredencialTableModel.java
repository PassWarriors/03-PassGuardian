package br.com.passwarriors.passguardian.ui.components;

import br.com.passwarriors.passguardian.model.Categoria;
import br.com.passwarriors.passguardian.model.Credencial;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

/**
 * Modelo da tabela de credenciais. Expõe somente metadados; a senha cifrada
 * e o nonce não são exibidos.
 */
public class CredencialTableModel extends AbstractTableModel {

    private static final String[] COLUNAS = {"Título", "Login", "Categoria", "Força"};

    private List<Credencial> credenciais = new ArrayList<>();

    public void setCredenciais(List<Credencial> credenciais) {
        this.credenciais = credenciais == null ? new ArrayList<>() : new ArrayList<>(credenciais);
        fireTableDataChanged();
    }

    public Credencial getCredencial(int linha) {
        return credenciais.get(linha);
    }

    public boolean isEmpty() {
        return credenciais.isEmpty();
    }

    @Override
    public int getRowCount() {
        return credenciais.size();
    }

    @Override
    public int getColumnCount() {
        return COLUNAS.length;
    }

    @Override
    public String getColumnName(int coluna) {
        return COLUNAS[coluna];
    }

    @Override
    public Class<?> getColumnClass(int coluna) {
        return String.class;
    }

    @Override
    public Object getValueAt(int linha, int coluna) {
        Credencial credencial = credenciais.get(linha);
        return switch (coluna) {
            case 0 -> credencial.getTitulo();
            case 1 -> credencial.getLogin();
            case 2 -> {
                Categoria categoria = credencial.getCategoria();
                yield categoria == null ? "Sem categoria" : categoria.getNome();
            }
            case 3 -> {
                if (credencial.getForca() != null) {
                    yield credencial.getForca() + "/100";
                }
                yield credencial.getNivelForca() == null ? "—" : credencial.getNivelForca();
            }
            default -> "";
        };
    }
}

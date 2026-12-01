package br.com.passwarriors.passguardian.controller;

import br.com.passwarriors.passguardian.model.Categoria;
import br.com.passwarriors.passguardian.service.CategoriaService;
import br.com.passwarriors.passguardian.service.SessaoUsuario;

import java.util.List;

/**
 * Coordena as operações de categorias entre a UI e o serviço.
 */
public class CategoriaController {

    private final CategoriaService categoriaService;

    public CategoriaController(CategoriaService categoriaService) {
        this.categoriaService = categoriaService;
    }

    public List<Categoria> listar(SessaoUsuario sessao) {
        return categoriaService.listar(sessao);
    }

    public Categoria criar(SessaoUsuario sessao, String nome) {
        return categoriaService.criar(sessao, nome);
    }

    public Categoria renomear(SessaoUsuario sessao, long id, String novoNome) {
        return categoriaService.renomear(sessao, id, novoNome);
    }

    public void excluir(SessaoUsuario sessao, long id) {
        categoriaService.excluir(sessao, id);
    }
}

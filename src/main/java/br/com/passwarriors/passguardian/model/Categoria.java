package br.com.passwarriors.passguardian.model;

import java.util.Objects;

/**
 * Categoria de credenciais pertencente a um único usuário.
 *
 * <p>O nome deve ser único por usuário; essa regra é garantida pelo banco e
 * validada pela camada de serviço.</p>
 */
public class Categoria {

    private Long id;
    private Usuario usuario;
    private String nome;

    public Categoria() {
    }

    public Categoria(Usuario usuario, String nome) {
        this.usuario = usuario;
        this.nome = nome;
    }

    public Categoria(Long id, Usuario usuario, String nome) {
        this.id = id;
        this.usuario = usuario;
        this.nome = nome;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (!(outro instanceof Categoria categoria)) {
            return false;
        }
        return id != null && Objects.equals(id, categoria.id);
    }

    @Override
    public int hashCode() {
        return id == null ? System.identityHashCode(this) : Objects.hash(id);
    }

    @Override
    public String toString() {
        Long usuarioId = usuario == null ? null : usuario.getId();
        return "Categoria{id=" + id + ", nome='" + nome + "', usuarioId=" + usuarioId + "}";
    }
}

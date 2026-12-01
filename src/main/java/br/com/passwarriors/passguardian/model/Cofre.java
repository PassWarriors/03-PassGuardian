package br.com.passwarriors.passguardian.model;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Cofre de credenciais pertencente a um único usuário.
 */
public class Cofre {

    private Long id;
    private Usuario usuario;
    private String nome;
    private LocalDateTime criadoEm;

    public Cofre() {
    }

    public Cofre(Usuario usuario, String nome) {
        this.usuario = usuario;
        this.nome = nome;
    }

    public Cofre(Long id, Usuario usuario, String nome, LocalDateTime criadoEm) {
        this.id = id;
        this.usuario = usuario;
        this.nome = nome;
        this.criadoEm = criadoEm;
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

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public void setCriadoEm(LocalDateTime criadoEm) {
        this.criadoEm = criadoEm;
    }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (!(outro instanceof Cofre cofre)) {
            return false;
        }
        return id != null && Objects.equals(id, cofre.id);
    }

    @Override
    public int hashCode() {
        return id == null ? System.identityHashCode(this) : Objects.hash(id);
    }

    @Override
    public String toString() {
        Long usuarioId = usuario == null ? null : usuario.getId();
        return "Cofre{id=" + id + ", nome='" + nome + "', usuarioId=" + usuarioId + "}";
    }
}

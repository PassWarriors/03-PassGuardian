package br.com.passwarriors.passguardian.model;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Credencial armazenada em um cofre.
 *
 * <p>A senha em claro não faz parte do modelo. Os campos
 * {@code senhaCifrada} e {@code nonce} carregam o resultado produzido pela
 * camada de segurança (AES-GCM) e são copiados defensivamente.</p>
 */
public class Credencial {

    private Long id;
    private String titulo;
    private String login;
    private byte[] senhaCifrada;
    private byte[] nonce;
    private String url;
    private String observacoes;
    private Cofre cofre;
    private Categoria categoria;
    private Integer forca;
    private String nivelForca;
    private LocalDateTime criadoEm;
    private LocalDateTime atualizadoEm;

    public Credencial() {
    }

    public Credencial(String titulo, String login, byte[] senhaCifrada, byte[] nonce,
                      Cofre cofre, Categoria categoria) {
        this.titulo = titulo;
        this.login = login;
        setSenhaCifrada(senhaCifrada);
        setNonce(nonce);
        this.cofre = cofre;
        this.categoria = categoria;
    }

    public Credencial(Long id, String titulo, String login, byte[] senhaCifrada, byte[] nonce,
                      String url, String observacoes, Cofre cofre, Categoria categoria,
                      Integer forca, String nivelForca,
                      LocalDateTime criadoEm, LocalDateTime atualizadoEm) {
        this.id = id;
        this.titulo = titulo;
        this.login = login;
        setSenhaCifrada(senhaCifrada);
        setNonce(nonce);
        this.url = url;
        this.observacoes = observacoes;
        this.cofre = cofre;
        this.categoria = categoria;
        this.forca = forca;
        this.nivelForca = nivelForca;
        this.criadoEm = criadoEm;
        this.atualizadoEm = atualizadoEm;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getLogin() {
        return login;
    }

    public void setLogin(String login) {
        this.login = login;
    }

    public byte[] getSenhaCifrada() {
        return senhaCifrada == null ? null : senhaCifrada.clone();
    }

    public void setSenhaCifrada(byte[] senhaCifrada) {
        this.senhaCifrada = senhaCifrada == null ? null : senhaCifrada.clone();
    }

    public byte[] getNonce() {
        return nonce == null ? null : nonce.clone();
    }

    public void setNonce(byte[] nonce) {
        this.nonce = nonce == null ? null : nonce.clone();
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getObservacoes() {
        return observacoes;
    }

    public void setObservacoes(String observacoes) {
        this.observacoes = observacoes;
    }

    public Cofre getCofre() {
        return cofre;
    }

    public void setCofre(Cofre cofre) {
        this.cofre = cofre;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public void setCategoria(Categoria categoria) {
        this.categoria = categoria;
    }

    public Integer getForca() {
        return forca;
    }

    public void setForca(Integer forca) {
        this.forca = forca;
    }

    public String getNivelForca() {
        return nivelForca;
    }

    public void setNivelForca(String nivelForca) {
        this.nivelForca = nivelForca;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public void setCriadoEm(LocalDateTime criadoEm) {
        this.criadoEm = criadoEm;
    }

    public LocalDateTime getAtualizadoEm() {
        return atualizadoEm;
    }

    public void setAtualizadoEm(LocalDateTime atualizadoEm) {
        this.atualizadoEm = atualizadoEm;
    }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (!(outro instanceof Credencial credencial)) {
            return false;
        }
        return id != null && Objects.equals(id, credencial.id);
    }

    @Override
    public int hashCode() {
        return id == null ? System.identityHashCode(this) : Objects.hash(id);
    }

    /**
     * Não expõe senha cifrada, nonce nem observações.
     */
    @Override
    public String toString() {
        Long cofreId = cofre == null ? null : cofre.getId();
        Long categoriaId = categoria == null ? null : categoria.getId();
        return "Credencial{id=" + id
                + ", titulo='" + titulo + "'"
                + ", login='" + login + "'"
                + ", cofreId=" + cofreId
                + ", categoriaId=" + categoriaId
                + ", forca=" + forca
                + ", nivelForca='" + nivelForca + "'"
                + ", senhaCifrada=" + (senhaCifrada == null ? "null" : "[protegida]")
                + ", nonce=" + (nonce == null ? "null" : "[protegido]")
                + "}";
    }
}

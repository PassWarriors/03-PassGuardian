package br.com.passwarriors.passguardian.model;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Usuário do PASSGUARDIAN.
 *
 * <p>Esta classe representa apenas os dados de domínio. Não contém SQL,
 * JDBC nem criptografia. O valor de {@code senhaHash} é produzido pela
 * camada de segurança e nunca deve conter a senha em claro.</p>
 */
public class Usuario {

    private Long id;
    private String nome;
    private String email;
    private String senhaHash;
    private String chaveRecuperacaoHash;
    private LocalDateTime criadoEm;

    public Usuario() {
    }

    public Usuario(String nome, String email, String senhaHash, String chaveRecuperacaoHash) {
        this.nome = nome;
        this.email = email;
        this.senhaHash = senhaHash;
        this.chaveRecuperacaoHash = chaveRecuperacaoHash;
    }

    public Usuario(Long id, String nome, String email, String senhaHash,
                   String chaveRecuperacaoHash, LocalDateTime criadoEm) {
        this.id = id;
        this.nome = nome;
        this.email = email;
        this.senhaHash = senhaHash;
        this.chaveRecuperacaoHash = chaveRecuperacaoHash;
        this.criadoEm = criadoEm;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getSenhaHash() {
        return senhaHash;
    }

    public void setSenhaHash(String senhaHash) {
        this.senhaHash = senhaHash;
    }

    public String getChaveRecuperacaoHash() {
        return chaveRecuperacaoHash;
    }

    public void setChaveRecuperacaoHash(String chaveRecuperacaoHash) {
        this.chaveRecuperacaoHash = chaveRecuperacaoHash;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public void setCriadoEm(LocalDateTime criadoEm) {
        this.criadoEm = criadoEm;
    }

    /**
     * Compara usuários pelo identificador persistido. Usuários ainda sem
     * identificador são comparados pela referência, como é habitual em JPA.
     */
    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (!(outro instanceof Usuario usuario)) {
            return false;
        }
        return id != null && Objects.equals(id, usuario.id);
    }

    @Override
    public int hashCode() {
        return id == null ? System.identityHashCode(this) : Objects.hash(id);
    }

    /**
     * Não expõe hashes de senha ou de recuperação.
     */
    @Override
    public String toString() {
        return "Usuario{id=" + id + ", nome='" + nome + "', email='" + email + "'}";
    }
}

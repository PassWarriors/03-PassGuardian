package br.com.passwarriors.passguardian.modelo;

/**
 * Usuário do PassGuardian.
 *
 * <p>O hash da senha serve apenas para validar o perfil local. A chave de
 * criptografia é derivada novamente a partir da senha e do salt de
 * criptografia ao abrir a sessão.</p>
 */
public class Usuario {

    private int id;
    private String nome;
    private String email;
    private String senhaHash;
    private String saltAutenticacao;
    private String saltCriptografia;

    public Usuario() {
    }

    public Usuario(String nome, String email, String senhaHash,
                   String saltAutenticacao, String saltCriptografia) {
        this.nome = nome;
        this.email = email;
        this.senhaHash = senhaHash;
        this.saltAutenticacao = saltAutenticacao;
        this.saltCriptografia = saltCriptografia;
    }

    public Usuario(int id, String nome, String email, String senhaHash,
                   String saltAutenticacao, String saltCriptografia) {
        this.id = id;
        this.nome = nome;
        this.email = email;
        this.senhaHash = senhaHash;
        this.saltAutenticacao = saltAutenticacao;
        this.saltCriptografia = saltCriptografia;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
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

    public String getSaltAutenticacao() {
        return saltAutenticacao;
    }

    public void setSaltAutenticacao(String saltAutenticacao) {
        this.saltAutenticacao = saltAutenticacao;
    }

    public String getSaltCriptografia() {
        return saltCriptografia;
    }

    public void setSaltCriptografia(String saltCriptografia) {
        this.saltCriptografia = saltCriptografia;
    }
}

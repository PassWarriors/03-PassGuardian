package br.com.passwarriors.passguardian.modelo;

/**
 * Credencial armazenada por um usuário.
 *
 * <p>A senha nunca é guardada em texto puro: o banco recebe apenas o texto
 * cifrado com AES-GCM e o IV usado na cifragem.</p>
 */
public class Credencial {

    private int id;
    private int usuarioId;
    private String servico;
    private String login;
    private String senhaCifrada;
    private String iv;
    private String observacoes;

    public Credencial() {
    }

    public Credencial(int usuarioId, String servico, String login,
                      String senhaCifrada, String iv, String observacoes) {
        this.usuarioId = usuarioId;
        this.servico = servico;
        this.login = login;
        this.senhaCifrada = senhaCifrada;
        this.iv = iv;
        this.observacoes = observacoes;
    }

    public Credencial(int id, int usuarioId, String servico, String login,
                      String senhaCifrada, String iv, String observacoes) {
        this.id = id;
        this.usuarioId = usuarioId;
        this.servico = servico;
        this.login = login;
        this.senhaCifrada = senhaCifrada;
        this.iv = iv;
        this.observacoes = observacoes;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getUsuarioId() {
        return usuarioId;
    }

    public void setUsuarioId(int usuarioId) {
        this.usuarioId = usuarioId;
    }

    public String getServico() {
        return servico;
    }

    public void setServico(String servico) {
        this.servico = servico;
    }

    public String getLogin() {
        return login;
    }

    public void setLogin(String login) {
        this.login = login;
    }

    public String getSenhaCifrada() {
        return senhaCifrada;
    }

    public void setSenhaCifrada(String senhaCifrada) {
        this.senhaCifrada = senhaCifrada;
    }

    public String getIv() {
        return iv;
    }

    public void setIv(String iv) {
        this.iv = iv;
    }

    public String getObservacoes() {
        return observacoes;
    }

    public void setObservacoes(String observacoes) {
        this.observacoes = observacoes;
    }
}

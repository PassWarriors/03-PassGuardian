package br.com.passwarriors.passguardian.service;

import br.com.passwarriors.passguardian.model.Usuario;

import javax.crypto.SecretKey;

/**
 * Sessão autenticada e desbloqueada.
 *
 * <p>A chave de dados (DEK) existe apenas em memória. {@link #encerrar()}
 * descarta a referência; a JVM não garante sobrescrita do material da chave,
 * mas novas operações passam a ser recusadas.</p>
 */
public final class SessaoUsuario {

    private final Usuario usuario;
    private SecretKey chaveDados;

    public SessaoUsuario(Usuario usuario, SecretKey chaveDados) {
        if (usuario == null || usuario.getId() == null) {
            throw new IllegalArgumentException("A sessão exige um usuário persistido.");
        }
        if (chaveDados == null) {
            throw new IllegalArgumentException("A sessão exige uma chave de dados desbloqueada.");
        }
        this.usuario = usuario;
        this.chaveDados = chaveDados;
    }

    public Usuario getUsuario() {
        exigirAtiva();
        return usuario;
    }

    public long getUsuarioId() {
        exigirAtiva();
        return usuario.getId();
    }

    public SecretKey getChaveDados() {
        exigirAtiva();
        return chaveDados;
    }

    public boolean isAtiva() {
        return chaveDados != null;
    }

    public void encerrar() {
        chaveDados = null;
    }

    private void exigirAtiva() {
        if (chaveDados == null) {
            throw new IllegalStateException("A sessão foi encerrada.");
        }
    }

    @Override
    public String toString() {
        return "SessaoUsuario{usuarioId=" + usuario.getId()
                + ", email='" + usuario.getEmail() + "'"
                + ", ativa=" + isAtiva() + "}";
    }
}

package br.com.passwarriors.passguardian.controle;

/**
 * Perfil usado para abrir o cofre local.
 *
 * <p>O e-mail identifica o perfil no armazenamento; o nome é o texto
 * exibido na interface. No modo {@code Senhas.txt}, o nome escolhido na
 * primeira abertura vira o identificador do perfil.</p>
 */
public final class PerfilLocal {

    private final String email;
    private final String nome;

    public PerfilLocal(String email, String nome) {
        this.email = email;
        this.nome = nome;
    }

    public String email() {
        return email;
    }

    public String nome() {
        return nome;
    }
}

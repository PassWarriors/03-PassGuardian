package br.com.passwarriors.passguardian.controle;

/**
 * Perfil usado para abrir o cofre local.
 *
 * <p>O e-mail identifica o perfil no armazenamento; o nome é o texto
 * exibido na interface. No modo {@code Senhas.txt}, o nome escolhido na
 * primeira abertura vira o identificador do perfil.</p>
 */
public record PerfilLocal(String email, String nome) {
}

package br.com.passwarriors.passguardian.controle;

/**
 * Configuração do perfil local usado quando o PassGuardian é aberto sem
 * uma tela de login.
 *
 * <p>A autenticação é responsabilidade do sistema externo. Neste projeto,
 * a sessão local serve para abrir o cofre diretamente e manter a chave de
 * criptografia disponível em memória.</p>
 */
public final class SessaoLocal {

    private static final String EMAIL_PADRAO = "root";
    private static final String SENHA_PADRAO = "toor";
    private static final String NOME_PADRAO = "Perfil local";

    private SessaoLocal() {
    }

    public static String email() {
        return valor("PASSGUARDIAN_EMAIL", EMAIL_PADRAO).trim();
    }

    public static String senha() {
        return valor("PASSGUARDIAN_SENHA", SENHA_PADRAO);
    }

    public static String nome() {
        return valor("PASSGUARDIAN_NOME", NOME_PADRAO).trim();
    }

    private static String valor(String chave, String padrao) {
        String configurado = System.getProperty(chave);

        if (configurado == null) {
            configurado = System.getenv(chave);
        }

        return configurado == null || configurado.trim().isEmpty() ? padrao : configurado;
    }
}

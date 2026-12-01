package br.com.passwarriors.passguardian.integration.hibp;

/**
 * Resultado de uma consulta ao Have I Been Pwned.
 *
 * <p>{@link Status#INDISPONIVEL} indica falha de rede ou resposta inválida;
 * nesse caso, o serviço não deve afirmar que a senha está segura.</p>
 */
public record ResultadoHibp(Status status, long ocorrencias) {

    public enum Status {
        VAZADA,
        NAO_VAZADA,
        INDISPONIVEL
    }

    public ResultadoHibp {
        if (status == null) {
            throw new IllegalArgumentException("O status do resultado HIBP é obrigatório.");
        }
        if (ocorrencias < 0) {
            throw new IllegalArgumentException("O número de ocorrências não pode ser negativo.");
        }
    }

    public static ResultadoHibp vazada(long ocorrencias) {
        return new ResultadoHibp(Status.VAZADA, ocorrencias);
    }

    public static ResultadoHibp naoVazada() {
        return new ResultadoHibp(Status.NAO_VAZADA, 0);
    }

    public static ResultadoHibp indisponivel() {
        return new ResultadoHibp(Status.INDISPONIVEL, 0);
    }

    public boolean isVazada() {
        return status == Status.VAZADA;
    }

    public boolean isIndisponivel() {
        return status == Status.INDISPONIVEL;
    }
}

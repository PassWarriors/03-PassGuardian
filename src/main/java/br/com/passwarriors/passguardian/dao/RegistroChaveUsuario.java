package br.com.passwarriors.passguardian.dao;

import java.util.Arrays;

/**
 * Registro persistido do material de chave de um usuário.
 *
 * <p>Não é uma entidade de domínio. Contém apenas dados já protegidos:
 * salt e parâmetros do KDF, DEK cifrada e nonce do encapsulamento. A senha
 * mestra e a KEK nunca fazem parte deste registro.</p>
 */
public record RegistroChaveUsuario(
        long usuarioId,
        int versao,
        byte[] kdfSalt,
        int kdfMemoriaKb,
        int kdfIteracoes,
        int kdfParalelismo,
        byte[] dekCifrada,
        byte[] dekNonce) {

    public RegistroChaveUsuario {
        if (usuarioId <= 0) {
            throw new IllegalArgumentException("O id do usuário deve ser positivo.");
        }
        if (versao <= 0) {
            throw new IllegalArgumentException("A versão do formato de chave deve ser positiva.");
        }
        if (kdfSalt == null || kdfSalt.length < 16) {
            throw new IllegalArgumentException("O salt do KDF deve ter pelo menos 16 bytes.");
        }
        if (kdfMemoriaKb <= 0 || kdfIteracoes <= 0 || kdfParalelismo <= 0) {
            throw new IllegalArgumentException("Os parâmetros do KDF devem ser positivos.");
        }
        if (dekCifrada == null || dekCifrada.length == 0) {
            throw new IllegalArgumentException("A DEK cifrada não pode ser vazia.");
        }
        if (dekNonce == null || dekNonce.length != 12) {
            throw new IllegalArgumentException("O nonce da DEK deve ter 12 bytes.");
        }

        kdfSalt = kdfSalt.clone();
        dekCifrada = dekCifrada.clone();
        dekNonce = dekNonce.clone();
    }

    @Override
    public byte[] kdfSalt() {
        return kdfSalt.clone();
    }

    @Override
    public byte[] dekCifrada() {
        return dekCifrada.clone();
    }

    @Override
    public byte[] dekNonce() {
        return dekNonce.clone();
    }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (!(outro instanceof RegistroChaveUsuario registro)) {
            return false;
        }
        return usuarioId == registro.usuarioId
                && versao == registro.versao
                && kdfMemoriaKb == registro.kdfMemoriaKb
                && kdfIteracoes == registro.kdfIteracoes
                && kdfParalelismo == registro.kdfParalelismo
                && Arrays.equals(kdfSalt, registro.kdfSalt)
                && Arrays.equals(dekCifrada, registro.dekCifrada)
                && Arrays.equals(dekNonce, registro.dekNonce);
    }

    @Override
    public int hashCode() {
        int resultado = Long.hashCode(usuarioId);
        resultado = 31 * resultado + versao;
        resultado = 31 * resultado + Arrays.hashCode(kdfSalt);
        resultado = 31 * resultado + kdfMemoriaKb;
        resultado = 31 * resultado + kdfIteracoes;
        resultado = 31 * resultado + kdfParalelismo;
        resultado = 31 * resultado + Arrays.hashCode(dekCifrada);
        resultado = 31 * resultado + Arrays.hashCode(dekNonce);
        return resultado;
    }

    @Override
    public String toString() {
        return "RegistroChaveUsuario{usuarioId=" + usuarioId
                + ", versao=" + versao
                + ", kdfSalt=[protegido]"
                + ", kdfMemoriaKb=" + kdfMemoriaKb
                + ", kdfIteracoes=" + kdfIteracoes
                + ", kdfParalelismo=" + kdfParalelismo
                + ", dekCifrada=[protegida]"
                + ", dekNonce=[protegido]}";
    }
}

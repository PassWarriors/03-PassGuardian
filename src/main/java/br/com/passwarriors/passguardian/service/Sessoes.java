package br.com.passwarriors.passguardian.service;

/**
 * Verificações comuns de sessão.
 */
final class Sessoes {

    private Sessoes() {
    }

    static void exigirAtiva(SessaoUsuario sessao) {
        if (sessao == null || !sessao.isAtiva()) {
            throw new ServiceException("Sessão inválida ou encerrada.");
        }
    }
}

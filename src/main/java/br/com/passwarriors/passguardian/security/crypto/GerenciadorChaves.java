package br.com.passwarriors.passguardian.security.crypto;

import br.com.passwarriors.passguardian.dao.ChaveUsuarioDAO;
import br.com.passwarriors.passguardian.dao.RegistroChaveUsuario;
import br.com.passwarriors.passguardian.security.Argon2id;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Arrays;

/**
 * Gerencia a hierarquia de chaves do usuário.
 *
 * <pre>
 * senha mestra + salt
 *        │ Argon2id
 *        ▼
 *       KEK (256 bits)
 *        │ AES-GCM
 *        ▼
 *   DEK encapsulada  ──►  credenciais
 * </pre>
 *
 * <p>A senha mestra, a KEK e a DEK em claro nunca são persistidas. A DEK é
 * devolvida em memória apenas após o desbloqueio e deve ser descartada ao
 * encerrar a sessão.</p>
 */
public class GerenciadorChaves {

    public static final int VERSAO_FORMATO = 1;

    private static final int KDF_MEMORIA_KB = 65_536;
    private static final int KDF_ITERACOES = 3;
    private static final int KDF_PARALELISMO = 2;
    private static final int TAMANHO_SALT = 16;
    private static final int TAMANHO_DEK = 32;

    private final ChaveUsuarioDAO chaveUsuarioDAO;
    private final AesGcmCipher aes;
    private final SecureRandom aleatorio = new SecureRandom();

    public GerenciadorChaves(ChaveUsuarioDAO chaveUsuarioDAO, AesGcmCipher aes) {
        this.chaveUsuarioDAO = chaveUsuarioDAO;
        this.aes = aes;
    }

    /**
     * Cria a DEK, encapsula com uma KEK derivada da senha mestra e persiste o
     * material protegido. Devolve a DEK em memória para a sessão recém-criada.
     */
    public SecretKey criar(Connection conexao, long usuarioId, String senhaMestra)
            throws SQLException {
        validarSenha(senhaMestra);

        byte[] salt = new byte[TAMANHO_SALT];
        aleatorio.nextBytes(salt);

        byte[] dek = new byte[TAMANHO_DEK];
        aleatorio.nextBytes(dek);

        byte[] kek = derivarKek(senhaMestra, salt, KDF_MEMORIA_KB, KDF_ITERACOES, KDF_PARALELISMO);
        try {
            SecretKey chaveKek = new SecretKeySpec(kek, "AES");
            TextoCifrado dekProtegida = aes.cifrar(dek, chaveKek);

            RegistroChaveUsuario registro = new RegistroChaveUsuario(
                    usuarioId,
                    VERSAO_FORMATO,
                    salt,
                    KDF_MEMORIA_KB,
                    KDF_ITERACOES,
                    KDF_PARALELISMO,
                    dekProtegida.getConteudo(),
                    dekProtegida.getNonce());

            chaveUsuarioDAO.inserir(conexao, registro);
            return new SecretKeySpec(dek, "AES");
        } finally {
            Arrays.fill(kek, (byte) 0);
            Arrays.fill(dek, (byte) 0);
        }
    }

    /**
     * Deriva a KEK e desencapsula a DEK.
     *
     * @throws CriptografiaException se o material não existir, estiver
     *                               corrompido ou a senha mestra não conferir
     */
    public SecretKey desbloquear(Connection conexao, long usuarioId, String senhaMestra)
            throws SQLException {
        validarSenha(senhaMestra);

        RegistroChaveUsuario registro = chaveUsuarioDAO.buscarPorUsuario(conexao, usuarioId)
                .orElseThrow(() -> new CriptografiaException("Material de chave não encontrado."));

        byte[] kek = derivarKek(
                senhaMestra,
                registro.kdfSalt(),
                registro.kdfMemoriaKb(),
                registro.kdfIteracoes(),
                registro.kdfParalelismo());

        byte[] dek = null;
        try {
            SecretKey chaveKek = new SecretKeySpec(kek, "AES");
            dek = aes.decifrarBytes(registro.dekCifrada(), registro.dekNonce(), chaveKek);
            if (dek.length != TAMANHO_DEK) {
                throw new CriptografiaException("Material de chave com tamanho inválido.");
            }
            return new SecretKeySpec(dek, "AES");
        } finally {
            Arrays.fill(kek, (byte) 0);
            if (dek != null) {
                Arrays.fill(dek, (byte) 0);
            }
        }
    }

    /**
     * Reencapsula a DEK com uma KEK derivada da nova senha mestra. As
     * credenciais não precisam ser recifradas.
     */
    public void alterarSenha(Connection conexao, long usuarioId,
                             String senhaAtual, String novaSenha) throws SQLException {
        validarSenha(novaSenha);

        SecretKey chaveDek = desbloquear(conexao, usuarioId, senhaAtual);
        byte[] dek = chaveDek.getEncoded();
        if (dek == null || dek.length != TAMANHO_DEK) {
            throw new CriptografiaException("Material de chave com tamanho inválido.");
        }

        byte[] salt = new byte[TAMANHO_SALT];
        aleatorio.nextBytes(salt);
        byte[] kek = derivarKek(novaSenha, salt, KDF_MEMORIA_KB, KDF_ITERACOES, KDF_PARALELISMO);

        try {
            SecretKey chaveKek = new SecretKeySpec(kek, "AES");
            TextoCifrado dekProtegida = aes.cifrar(dek, chaveKek);

            RegistroChaveUsuario registro = new RegistroChaveUsuario(
                    usuarioId,
                    VERSAO_FORMATO,
                    salt,
                    KDF_MEMORIA_KB,
                    KDF_ITERACOES,
                    KDF_PARALELISMO,
                    dekProtegida.getConteudo(),
                    dekProtegida.getNonce());

            if (!chaveUsuarioDAO.atualizar(conexao, registro)) {
                throw new CriptografiaException("Não foi possível atualizar o material de chave.");
            }
        } finally {
            Arrays.fill(kek, (byte) 0);
            Arrays.fill(dek, (byte) 0);
        }
    }

    private static byte[] derivarKek(String senhaMestra, byte[] salt,
                                     int memoriaKb, int iteracoes, int paralelismo) {
        char[] caracteres = senhaMestra.toCharArray();
        try {
            return Argon2id.derivar(
                    caracteres, salt, memoriaKb, iteracoes, paralelismo, TAMANHO_DEK);
        } finally {
            Arrays.fill(caracteres, '\0');
        }
    }

    private static void validarSenha(String senha) {
        if (senha == null || senha.isEmpty()) {
            throw new IllegalArgumentException("A senha mestra não pode ser vazia.");
        }
        if (senha.length() > 1024) {
            throw new IllegalArgumentException("A senha mestra excede o tamanho máximo.");
        }
    }
}

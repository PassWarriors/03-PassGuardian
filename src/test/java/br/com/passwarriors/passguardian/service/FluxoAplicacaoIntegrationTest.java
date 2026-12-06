package br.com.passwarriors.passguardian.service;

import br.com.passwarriors.passguardian.config.DatabaseConfig;
import br.com.passwarriors.passguardian.dao.CategoriaDAO;
import br.com.passwarriors.passguardian.dao.ChaveUsuarioDAO;
import br.com.passwarriors.passguardian.dao.CofreDAO;
import br.com.passwarriors.passguardian.dao.CredencialDAO;
import br.com.passwarriors.passguardian.dao.UsuarioDAO;
import br.com.passwarriors.passguardian.database.DatabaseConnection;
import br.com.passwarriors.passguardian.integration.hibp.HibpClient;
import br.com.passwarriors.passguardian.integration.hibp.ResultadoHibp;
import br.com.passwarriors.passguardian.model.Categoria;
import br.com.passwarriors.passguardian.model.Cofre;
import br.com.passwarriors.passguardian.model.Credencial;
import br.com.passwarriors.passguardian.security.crypto.AesGcmCipher;
import br.com.passwarriors.passguardian.security.crypto.GerenciadorChaves;
import br.com.passwarriors.passguardian.security.hashing.PasswordHasher;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.net.URI;
import java.net.http.HttpClient;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@EnabledIfEnvironmentVariable(named = "PASSGUARDIAN_TEST_DB_URL", matches = ".+")
class FluxoAplicacaoIntegrationTest {

    private DatabaseConnection database;
    private AutenticacaoService autenticacaoService;
    private CofreService cofreService;
    private CategoriaService categoriaService;
    private CredencialService credencialService;

    @BeforeEach
    void preparar() throws SQLException {
        DatabaseConfig config = new DatabaseConfig(
                System.getenv("PASSGUARDIAN_TEST_DB_URL"),
                System.getenv("PASSGUARDIAN_TEST_DB_USER"),
                System.getenv("PASSGUARDIAN_TEST_DB_PASSWORD"));
        database = new DatabaseConnection(config);
        limparBanco();

        UsuarioDAO usuarioDAO = new UsuarioDAO();
        CofreDAO cofreDAO = new CofreDAO();
        CategoriaDAO categoriaDAO = new CategoriaDAO();
        CredencialDAO credencialDAO = new CredencialDAO();
        ChaveUsuarioDAO chaveUsuarioDAO = new ChaveUsuarioDAO();

        PasswordHasher passwordHasher = new PasswordHasher();
        AesGcmCipher aes = new AesGcmCipher();
        GerenciadorChaves gerenciadorChaves = new GerenciadorChaves(chaveUsuarioDAO, aes);

        autenticacaoService = new AutenticacaoService(
                database, usuarioDAO, passwordHasher, gerenciadorChaves);
        cofreService = new CofreService(database, cofreDAO, credencialDAO);
        categoriaService = new CategoriaService(database, categoriaDAO, credencialDAO);
        credencialService = new CredencialService(
                database, credencialDAO, cofreDAO, categoriaDAO, aes,
                new HibpFake(ResultadoHibp.vazada(7)));
    }

    @AfterEach
    void encerrar() throws SQLException {
        if (database != null) {
            limparBanco();
        }
    }

    @Test
    void cadastroEAutenticacaoDesbloqueiamAMesmaDeK() {
        SessaoUsuario cadastro = autenticacaoService.cadastrar(
                "Júlio", "Julio@Example.com", "SenhaMestra!123");
        assertNotNull(cadastro.getUsuario().getId());
        assertNotNull(cadastro.getChaveDados());

        SessaoUsuario login = autenticacaoService.autenticar(
                "julio@example.com", "SenhaMestra!123");
        assertEquals(cadastro.getUsuario().getId(), login.getUsuario().getId());
        assertNotNull(login.getChaveDados());

        assertThrows(ServiceException.class,
                () -> autenticacaoService.autenticar("julio@example.com", "SenhaErrada!123"));

        autenticacaoService.encerrar(cadastro);
        assertFalse(cadastro.isAtiva());
        assertThrows(IllegalStateException.class, cadastro::getChaveDados);
    }

    @Test
    void fluxoDeCofreCategoriaECredencial() {
        SessaoUsuario sessao = autenticacaoService.cadastrar(
                "Júlio", "julio@example.com", "SenhaMestra!123");

        Cofre cofre = cofreService.criar(sessao, "Pessoal");
        Categoria categoria = categoriaService.criar(sessao, "E-mail");

        Credencial credencial = credencialService.criar(
                sessao, cofre.getId(), categoria.getId(),
                "Conta de e-mail", "julio@example.com", "MinhaSenha!42",
                "https://mail.example.com", "Conta principal");

        assertEquals("MinhaSenha!42",
                credencialService.revelarSenha(sessao, credencial.getId()));
        assertEquals(1, credencialService.listarPorCofre(sessao, cofre.getId()).size());
        assertNotNull(credencial.getForca());
        assertNotNull(credencial.getNivelForca());
        assertTrue(credencial.getForca() >= 0 && credencial.getForca() <= 100);

        Credencial atualizada = credencialService.atualizar(
                sessao, credencial.getId(), cofre.getId(), categoria.getId(),
                "Conta de e-mail", "julio@example.com", "NovaSenha!43",
                null, null);

        assertEquals("NovaSenha!43",
                credencialService.revelarSenha(sessao, credencial.getId()));
        assertNotNull(atualizada.getForca());
        assertNotNull(atualizada.getNivelForca());
        assertEquals(ResultadoHibp.Status.VAZADA,
                credencialService.verificarVazamento(sessao, credencial.getId()).status());

        credencialService.excluir(sessao, credencial.getId());
        categoriaService.excluir(sessao, categoria.getId());
        cofreService.excluir(sessao, cofre.getId());

        assertTrue(cofreService.listar(sessao).isEmpty());
    }

    @Test
    void impedeAcessoDeOutroUsuario() {
        SessaoUsuario dono = autenticacaoService.cadastrar(
                "Dono", "dono@example.com", "SenhaMestra!123");
        Cofre cofre = cofreService.criar(dono, "Privado");
        Categoria categoria = categoriaService.criar(dono, "Privada");
        Credencial credencial = credencialService.criar(
                dono, cofre.getId(), categoria.getId(),
                "Banco", "titular", "Segredo!123", null, null);

        SessaoUsuario intruso = autenticacaoService.cadastrar(
                "Intruso", "intruso@example.com", "OutraSenha!456");

        assertTrue(cofreService.listar(intruso).isEmpty());
        assertThrows(ServiceException.class,
                () -> credencialService.listarPorCofre(intruso, cofre.getId()));
        assertThrows(ServiceException.class,
                () -> credencialService.revelarSenha(intruso, credencial.getId()));
        assertThrows(ServiceException.class,
                () -> credencialService.criar(
                        intruso, cofre.getId(), categoria.getId(),
                        "Ataque", "x", "y", null, null));
        assertThrows(ServiceException.class,
                () -> cofreService.excluir(intruso, cofre.getId()));

        Cofre cofreDoIntruso = cofreService.criar(intruso, "Cofre do intruso");
        assertThrows(ServiceException.class,
                () -> credencialService.criar(
                        intruso, cofreDoIntruso.getId(), categoria.getId(),
                        "Categoria alheia", "x", "y", null, null));
    }

    @Test
    void impedeExcluirCofreECategoriaComCredenciais() {
        SessaoUsuario sessao = autenticacaoService.cadastrar(
                "Júlio", "julio@example.com", "SenhaMestra!123");
        Cofre cofre = cofreService.criar(sessao, "Trabalho");
        Categoria categoria = categoriaService.criar(sessao, "Sistemas");
        Credencial credencial = credencialService.criar(
                sessao, cofre.getId(), categoria.getId(),
                "VPN", "usuario", "Senha!123", null, null);

        assertThrows(ServiceException.class,
                () -> cofreService.excluir(sessao, cofre.getId()));
        assertThrows(ServiceException.class,
                () -> categoriaService.excluir(sessao, categoria.getId()));

        credencialService.excluir(sessao, credencial.getId());
        categoriaService.excluir(sessao, categoria.getId());
        cofreService.excluir(sessao, cofre.getId());
    }

    @Test
    void trocaDeSenhaMestraMantemOsDados() {
        SessaoUsuario sessao = autenticacaoService.cadastrar(
                "Júlio", "julio@example.com", "SenhaMestra!123");
        Cofre cofre = cofreService.criar(sessao, "Pessoal");
        Credencial credencial = credencialService.criar(
                sessao, cofre.getId(), null,
                "Site", "login", "SenhaDoSite!123", null, null);

        autenticacaoService.alterarSenha(sessao, "SenhaMestra!123", "NovaMestra!456");

        assertEquals("SenhaDoSite!123",
                credencialService.revelarSenha(sessao, credencial.getId()));

        assertThrows(ServiceException.class,
                () -> autenticacaoService.autenticar("julio@example.com", "SenhaMestra!123"));

        SessaoUsuario novoLogin = autenticacaoService.autenticar(
                "julio@example.com", "NovaMestra!456");
        assertEquals("SenhaDoSite!123",
                credencialService.revelarSenha(novoLogin, credencial.getId()));
    }

    @Test
    void impedeCategoriaDuplicada() {
        SessaoUsuario sessao = autenticacaoService.cadastrar(
                "Júlio", "julio@example.com", "SenhaMestra!123");
        categoriaService.criar(sessao, "Trabalho");

        assertThrows(ServiceException.class,
                () -> categoriaService.criar(sessao, "trabalho"));
    }

    private void limparBanco() throws SQLException {
        try (Connection conexao = database.getConnection();
             Statement comando = conexao.createStatement()) {
            comando.executeUpdate("DELETE FROM credenciais");
            comando.executeUpdate("DELETE FROM categorias");
            comando.executeUpdate("DELETE FROM cofres");
            comando.executeUpdate("DELETE FROM chaves_usuario");
            comando.executeUpdate("DELETE FROM usuarios");
        }
    }

    private static final class HibpFake extends HibpClient {

        private final ResultadoHibp resultado;

        private HibpFake(ResultadoHibp resultado) {
            super(HttpClient.newHttpClient(), URI.create("http://127.0.0.1:1/range/"));
            this.resultado = resultado;
        }

        @Override
        public ResultadoHibp consultar(String senha) {
            return resultado;
        }
    }
}

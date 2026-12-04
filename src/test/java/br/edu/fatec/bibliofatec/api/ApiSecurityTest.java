package br.edu.fatec.bibliofatec.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * DAST manual (OWASP Top 10) contra a API: A01 controle de acesso,
 * A03 injecao, A05 configuracao insegura e A09 falhas de log/exposicao.
 */
@DisplayName("Seguranca (DAST): OWASP Top 10")
class ApiSecurityTest {

    private static ApiServer api;
    private static HttpClient http;
    private static final ObjectMapper JSON = new ObjectMapper();

    @BeforeAll
    static void iniciar() {
        api = new ApiServer();
        api.start();
        http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    }

    @AfterAll
    static void encerrar() {
        api.close();
    }

    private HttpResponse<String> post(String caminho, String corpo, String token) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(api.urlBase() + caminho))
                .timeout(Duration.ofSeconds(5))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(corpo));
        if (token != null) {
            b.header("Authorization", "Bearer " + token);
        }
        return http.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> get(String caminho, String autorizacao) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(api.urlBase() + caminho))
                .timeout(Duration.ofSeconds(5))
                .GET();
        if (autorizacao != null) {
            b.header("Authorization", autorizacao);
        }
        return http.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    private String login() throws Exception {
        HttpResponse<String> r = post("/api/login",
                "{\"matricula\":\"2026001\",\"senha\":\"123456\"}", null);
        return JSON.readTree(r.body()).get("token").asText();
    }

    @Test
    @DisplayName("A03: SQL Injection na matricula e barrada na validacao (400)")
    void sqlInjectionNoLogin() throws Exception {
        HttpResponse<String> r = post("/api/login",
                "{\"matricula\":\"' OR 1=1 --\",\"senha\":\"x\"}", null);

        assertEquals(400, r.statusCode());
        assertFalse(r.body().contains("SQL"));
        assertFalse(r.body().contains("Exception"));
    }

    @Test
    @DisplayName("A03: script no corpo nao e refletido nem quebra a API")
    void scriptNoLogin() throws Exception {
        HttpResponse<String> r = post("/api/login",
                "{\"matricula\":\"<script>alert(1)</script>\",\"senha\":\"x\"}", null);

        assertEquals(400, r.statusCode());
        assertFalse(r.body().contains("<script>"));
    }

    @Test
    @DisplayName("A03: ISBN com carga maliciosa e rejeitado")
    void injectionNoIsbn() throws Exception {
        String token = login();

        HttpResponse<String> r = post("/api/emprestimos",
                "{\"isbn\":\"978' OR '1'='1\",\"data\":\"2026-03-10\"}", token);

        assertEquals(400, r.statusCode());
        assertEquals("DADOS_INVALIDOS", JSON.readTree(r.body()).get("erro").asText());
    }

    @Test
    @DisplayName("A01: esquema de autorizacao invalido devolve 401")
    void esquemaDeAutorizacaoInvalido() throws Exception {
        assertEquals(401, get("/api/livros", "Basic YWRtaW46YWRtaW4=").statusCode());
        assertEquals(401, get("/api/livros", "Bearer ").statusCode());
    }

    @Test
    @DisplayName("A05: respostas nao expoem stack trace nem detalhes internos")
    void naoVazaStacktrace() throws Exception {
        String corpo = get("/api/emprestimos", "Bearer token-invalido").body();

        assertFalse(corpo.contains("java."));
        assertFalse(corpo.contains("Exception"));
        assertFalse(corpo.contains("at br.edu"));
    }

    @Test
    @DisplayName("A05: cabecalho de protecao contra MIME sniffing esta presente")
    void cabecalhosDeSeguranca() throws Exception {
        HttpResponse<String> r = get("/api/health", null);

        assertEquals("nosniff", r.headers().firstValue("X-Content-Type-Options").orElse(""));
        assertTrue(r.headers().firstValue("Content-Type").orElse("").startsWith("application/json"));
    }

    @Test
    @DisplayName("Metodo nao suportado nao executa acao (404)")
    void metodoNaoSuportado() throws Exception {
        String token = login();
        HttpRequest req = HttpRequest.newBuilder(URI.create(api.urlBase() + "/api/livros"))
                .timeout(Duration.ofSeconds(5))
                .header("Authorization", "Bearer " + token)
                .PUT(HttpRequest.BodyPublishers.ofString("{}"))
                .build();

        assertEquals(404, http.send(req, HttpResponse.BodyHandlers.ofString()).statusCode());
    }

    @Test
    @DisplayName("A09: erro de negocio retorna codigo estavel e mensagem, sem dados sensiveis")
    void erroDeNegocioControlado() throws Exception {
        String token = login();
        JsonNode erro = JSON.readTree(post("/api/emprestimos",
                "{\"isbn\":\"1111111111111\",\"data\":\"2026-03-10\"}", token).body());

        assertEquals("LIVRO_NAO_ENCONTRADO", erro.get("erro").asText());
        assertFalse(erro.toString().contains("token"));
    }
}

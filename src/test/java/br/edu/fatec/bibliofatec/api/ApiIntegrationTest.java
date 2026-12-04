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
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Integracao: API HTTP da BiblioFATEC")
class ApiIntegrationTest {

    private static ApiServer api;
    private static HttpClient http;
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String HOJE = "2026-03-10";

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

    private HttpResponse<String> get(String caminho, String token) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(api.urlBase() + caminho))
                .timeout(Duration.ofSeconds(5))
                .GET();
        if (token != null) {
            b.header("Authorization", "Bearer " + token);
        }
        return http.send(b.build(), HttpResponse.BodyHandlers.ofString());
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

    private String login(String matricula, String senha) throws Exception {
        HttpResponse<String> r = post("/api/login",
                "{\"matricula\":\"" + matricula + "\",\"senha\":\"" + senha + "\"}", null);
        assertEquals(200, r.statusCode());
        return JSON.readTree(r.body()).get("token").asText();
    }

    @Test
    @DisplayName("CT-01: health check responde 200 sem autenticacao")
    void healthCheck() throws Exception {
        HttpResponse<String> r = get("/api/health", null);

        assertEquals(200, r.statusCode());
        assertEquals("ok", JSON.readTree(r.body()).get("status").asText());
        assertTrue(r.headers().firstValue("Content-Type").orElse("").contains("application/json"));
    }

    @Test
    @DisplayName("CT-01: login com credenciais validas devolve token")
    void loginValido() throws Exception {
        HttpResponse<String> r = post("/api/login",
                "{\"matricula\":\"2026001\",\"senha\":\"123456\"}", null);

        assertEquals(200, r.statusCode());
        JsonNode body = JSON.readTree(r.body());
        assertFalse(body.get("token").asText().isBlank());
        assertEquals("2026001", body.get("matricula").asText());
    }

    @Test
    @DisplayName("CT-02: login com senha errada devolve 401")
    void loginComSenhaErrada() throws Exception {
        HttpResponse<String> r = post("/api/login",
                "{\"matricula\":\"2026001\",\"senha\":\"senha-errada\"}", null);

        assertEquals(401, r.statusCode());
        assertEquals("CREDENCIAIS_INVALIDAS", JSON.readTree(r.body()).get("erro").asText());
    }

    @Test
    @DisplayName("CT-03: acesso a recurso protegido sem token devolve 401")
    void acessoSemToken() throws Exception {
        assertEquals(401, get("/api/livros", null).statusCode());
        assertEquals(401, get("/api/emprestimos", null).statusCode());
    }

    @Test
    @DisplayName("Token inexistente devolve 401")
    void tokenInvalido() throws Exception {
        assertEquals(401, get("/api/livros", "token-que-nao-existe").statusCode());
    }

    @Test
    @DisplayName("Listagem de livros devolve o acervo e os status")
    void listarLivros() throws Exception {
        String token = login("2026001", "123456");

        HttpResponse<String> r = get("/api/livros", token);

        assertEquals(200, r.statusCode());
        JsonNode livros = JSON.readTree(r.body());
        assertTrue(livros.isArray());
        assertEquals(4, livros.size());
        assertNotNull(livros.get(0).get("status"));
    }

    @Test
    @DisplayName("Emprestimo via API responde 201 e calcula a data prevista")
    void emprestarViaApi() throws Exception {
        String token = login("2026001", "123456");

        HttpResponse<String> r = post("/api/emprestimos",
                "{\"isbn\":\"9788535902778\",\"data\":\"" + HOJE + "\"}", token);

        assertEquals(201, r.statusCode());
        JsonNode body = JSON.readTree(r.body());
        assertEquals(LocalDate.parse(HOJE).plusDays(7).toString(),
                body.get("dataPrevista").asText());
        assertEquals("ATIVO", body.get("status").asText());
    }

    @Test
    @DisplayName("Emprestimo de exemplar ja emprestado responde 409")
    void emprestimoDuplicadoViaApi() throws Exception {
        String token = login("2026003", "123456");
        post("/api/emprestimos", "{\"isbn\":\"9780201633610\",\"data\":\"" + HOJE + "\"}", token);

        HttpResponse<String> r = post("/api/emprestimos",
                "{\"isbn\":\"9780201633610\",\"data\":\"" + HOJE + "\"}", token);

        assertEquals(409, r.statusCode());
        assertEquals("LIVRO_INDISPONIVEL", JSON.readTree(r.body()).get("erro").asText());
    }

    @Test
    @DisplayName("ISBN invalido responde 400")
    void isbnInvalidoViaApi() throws Exception {
        String token = login("2026002", "123456");

        HttpResponse<String> r = post("/api/emprestimos",
                "{\"isbn\":\"123\",\"data\":\"" + HOJE + "\"}", token);

        assertEquals(400, r.statusCode());
        assertEquals("DADOS_INVALIDOS", JSON.readTree(r.body()).get("erro").asText());
    }

    @Test
    @DisplayName("Data em formato invalido responde 400")
    void dataInvalidaViaApi() throws Exception {
        String token = login("2026002", "123456");

        HttpResponse<String> r = post("/api/emprestimos",
                "{\"isbn\":\"9780321356680\",\"data\":\"10/03/2026\"}", token);

        assertEquals(400, r.statusCode());
    }

    @Test
    @DisplayName("Emprestimos do usuario autenticado sao listados")
    void listaEmprestimosDoUsuario() throws Exception {
        String token = login("2026002", "123456");
        post("/api/emprestimos", "{\"isbn\":\"9780321356680\",\"data\":\"" + HOJE + "\"}", token);

        HttpResponse<String> r = get("/api/emprestimos", token);

        assertEquals(200, r.statusCode());
        JsonNode lista = JSON.readTree(r.body());
        assertTrue(lista.size() >= 1);
        assertEquals("9780321356680", lista.get(lista.size() - 1).get("isbn").asText());
    }

    @Test
    @DisplayName("Login de matricula inexistente devolve 401 sem revelar cadastro")
    void loginMatriculaInexistente() throws Exception {
        HttpResponse<String> r = post("/api/login",
                "{\"matricula\":\"9999999\",\"senha\":\"123456\"}", null);

        assertEquals(401, r.statusCode());
    }
}

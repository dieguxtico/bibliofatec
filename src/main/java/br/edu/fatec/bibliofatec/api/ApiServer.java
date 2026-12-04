package br.edu.fatec.bibliofatec.api;

import br.edu.fatec.bibliofatec.BibliotecaService;
import br.edu.fatec.bibliofatec.Emprestimo;
import br.edu.fatec.bibliofatec.ErroBiblioteca;
import br.edu.fatec.bibliofatec.Livro;
import br.edu.fatec.bibliofatec.RegraNegocioException;
import br.edu.fatec.bibliofatec.TipoUsuario;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * API HTTP minima da BiblioFATEC, usada para os testes de integracao,
 * seguranca (DAST) e carga. Sem framework: apenas o HttpServer do JDK.
 */
public class ApiServer implements AutoCloseable {

    private static final Pattern MATRICULA = Pattern.compile("^\\d{7}$");
    private static final Pattern ISBN = Pattern.compile("^\\d{10}$|^\\d{13}$");
    private static final String SENHA_PADRAO = "123456";

    private final BibliotecaService service;
    private final ObjectMapper json = new ObjectMapper();
    private final Map<String, String> tokens = new HashMap<>();
    private HttpServer server;

    public ApiServer() {
        this(0);
    }

    public ApiServer(int porta) {
        this.service = new BibliotecaService();
        semearDados();
        try {
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", porta), 0);
        } catch (IOException e) {
            throw new IllegalStateException("Nao foi possivel iniciar a API", e);
        }
        server.createContext("/api/", this::rotear);
        server.setExecutor(java.util.concurrent.Executors.newFixedThreadPool(16));
    }

    private void semearDados() {
        service.cadastrarUsuario("2026001", "Ana Souza", "ana.souza@fatec.sp.gov.br", TipoUsuario.ALUNO);
        service.cadastrarUsuario("2026002", "Bruno Lima", "bruno.lima@fatec.sp.gov.br", TipoUsuario.PROFESSOR);
        service.cadastrarUsuario("2026003", "Carla Dias", "carla.dias@fatec.sp.gov.br", TipoUsuario.SERVIDOR);

        service.cadastrarLivro("9788535902778", "Clean Code", "Robert C. Martin");
        service.cadastrarLivro("9780132350884", "Effective Java", "Joshua Bloch");
        service.cadastrarLivro("9780201633610", "Design Patterns", "Erich Gamma");
        service.cadastrarLivro("9780321356680", "Refactoring", "Martin Fowler");
    }

    public void start() {
        server.start();
    }

    public int getPorta() {
        return server.getAddress().getPort();
    }

    public String urlBase() {
        return "http://127.0.0.1:" + getPorta();
    }

    public BibliotecaService getService() {
        return service;
    }

    @Override
    public void close() {
        if (server != null) {
            server.stop(0);
        }
    }

    // ------------------------------------------------------------------ rotas

    private void rotear(HttpExchange ex) throws IOException {
        try {
            String caminho = ex.getRequestURI().getPath();
            String metodo = ex.getRequestMethod();

            if ("/api/health".equals(caminho) && "GET".equals(metodo)) {
                responder(ex, 200, json.createObjectNode().put("status", "ok"));
                return;
            }
            if ("/api/login".equals(caminho) && "POST".equals(metodo)) {
                login(ex);
                return;
            }
            String matricula = autenticar(ex);
            if (matricula == null) {
                erro(ex, 401, "NAO_AUTENTICADO", "Token ausente ou invalido");
                return;
            }
            if ("/api/livros".equals(caminho) && "GET".equals(metodo)) {
                listarLivros(ex);
                return;
            }
            if ("/api/emprestimos".equals(caminho) && "GET".equals(metodo)) {
                listarEmprestimos(ex, matricula);
                return;
            }
            if ("/api/emprestimos".equals(caminho) && "POST".equals(metodo)) {
                emprestar(ex, matricula);
                return;
            }
            erro(ex, 404, "ROTA_NAO_ENCONTRADA", "Recurso nao encontrado");
        } catch (RegraNegocioException e) {
            erro(ex, statusDoErro(e.getErro()), e.getErro().name(), e.getMessage());
        } catch (Exception e) {
            // Nunca devolver stack trace ao cliente (OWASP A05/A09).
            erro(ex, 500, "ERRO_INTERNO", "Erro interno do servidor");
        }
    }

    private void login(HttpExchange ex) throws IOException {
        JsonNode body = lerJson(ex);
        String matricula = texto(body, "matricula");
        String senha = texto(body, "senha");

        if (matricula == null || !MATRICULA.matcher(matricula).matches()
                || senha == null || senha.isEmpty()) {
            erro(ex, 400, "DADOS_INVALIDOS", "Matricula ou senha em formato invalido");
            return;
        }
        try {
            service.buscarUsuario(matricula);
        } catch (RegraNegocioException e) {
            erro(ex, 401, "CREDENCIAIS_INVALIDAS", "Matricula ou senha invalidos");
            return;
        }
        if (!SENHA_PADRAO.equals(senha)) {
            erro(ex, 401, "CREDENCIAIS_INVALIDAS", "Matricula ou senha invalidos");
            return;
        }
        String token = UUID.randomUUID().toString();
        tokens.put(token, matricula);
        ObjectNode resposta = json.createObjectNode();
        resposta.put("token", token);
        resposta.put("matricula", matricula);
        responder(ex, 200, resposta);
    }

    private String autenticar(HttpExchange ex) {
        String header = ex.getRequestHeaders().getFirst("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            return null;
        }
        String token = header.substring("Bearer ".length()).trim();
        return tokens.get(token);
    }

    private void listarLivros(HttpExchange ex) throws IOException {
        ArrayNode lista = json.createArrayNode();
        for (Livro livro : service.getLivros()) {
            ObjectNode item = json.createObjectNode();
            item.put("isbn", livro.getIsbn());
            item.put("titulo", livro.getTitulo());
            item.put("autor", livro.getAutor());
            item.put("status", livro.getStatus().name());
            lista.add(item);
        }
        responder(ex, 200, lista);
    }

    private void listarEmprestimos(HttpExchange ex, String matricula) throws IOException {
        ArrayNode lista = json.createArrayNode();
        for (Emprestimo e : service.emprestimosDoUsuario(matricula)) {
            lista.add(emprestimoJson(e));
        }
        responder(ex, 200, lista);
    }

    private void emprestar(HttpExchange ex, String matricula) throws IOException {
        JsonNode body = lerJson(ex);
        String isbn = texto(body, "isbn");
        String dataTexto = texto(body, "data");

        if (isbn == null) {
            erro(ex, 400, "DADOS_INVALIDOS", "ISBN obrigatorio");
            return;
        }
        String isbnNormalizado = isbn.replace("-", "").replace(" ", "");
        if (!ISBN.matcher(isbnNormalizado).matches()) {
            erro(ex, 400, "DADOS_INVALIDOS", "ISBN invalido");
            return;
        }
        LocalDate data;
        try {
            data = dataTexto == null ? LocalDate.now() : LocalDate.parse(dataTexto);
        } catch (DateTimeParseException e) {
            erro(ex, 400, "DADOS_INVALIDOS", "Data invalida (use AAAA-MM-DD)");
            return;
        }

        Emprestimo emprestimo = service.emprestar(matricula, isbnNormalizado, data);
        responder(ex, 201, emprestimoJson(emprestimo));
    }

    private ObjectNode emprestimoJson(Emprestimo e) {
        ObjectNode item = json.createObjectNode();
        item.put("id", e.getId());
        item.put("isbn", e.getIsbn());
        item.put("dataEmprestimo", e.getDataEmprestimo().toString());
        item.put("dataPrevista", e.getDataPrevista().toString());
        item.put("status", e.getStatus().name());
        item.put("renovacoes", e.getRenovacoes());
        return item;
    }

    // ------------------------------------------------------------- utilitarios

    private JsonNode lerJson(HttpExchange ex) throws IOException {
        try (InputStream in = ex.getRequestBody()) {
            byte[] bytes = in.readAllBytes();
            if (bytes.length == 0) {
                return json.createObjectNode();
            }
            return json.readTree(bytes);
        }
    }

    private static String texto(JsonNode node, String campo) {
        JsonNode valor = node.get(campo);
        return valor == null || valor.isNull() ? null : valor.asText();
    }

    private static int statusDoErro(ErroBiblioteca erro) {
        return switch (erro) {
            case USUARIO_NAO_ENCONTRADO, LIVRO_NAO_ENCONTRADO, EMPRESTIMO_NAO_ENCONTRADO -> 404;
            case DADOS_INVALIDOS -> 400;
            default -> 409;
        };
    }

    private void responder(HttpExchange ex, int status, JsonNode corpo) throws IOException {
        byte[] bytes = json.writeValueAsBytes(corpo);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = ex.getResponseBody()) {
            out.write(bytes);
        }
    }

    private void erro(HttpExchange ex, int status, String codigo, String mensagem) throws IOException {
        ObjectNode corpo = json.createObjectNode();
        corpo.put("erro", codigo);
        corpo.put("mensagem", mensagem);
        responder(ex, status, corpo);
    }

    public static void main(String[] args) throws Exception {
        int porta = args.length > 0 ? Integer.parseInt(args[0]) : 8080;
        ApiServer api = new ApiServer(porta);
        api.start();
        System.out.println("BiblioFATEC API em " + api.urlBase());
        Thread.currentThread().join();
    }
}

package br.edu.fatec.bibliofatec;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Nucleo de regras de negocio da BiblioFATEC.
 *
 * <p>Regras principais:
 * <ul>
 *   <li>ALUNO: 3 livros / 7 dias; SERVIDOR: 4 / 14; PROFESSOR: 5 / 21.</li>
 *   <li>Usuario com emprestimo atrasado ou multa &gt;= R$ 20,00 nao empresta.</li>
 *   <li>Multa de R$ 2,00 por dia de atraso, sem tolerancia.</li>
 *   <li>No maximo 2 renovacoes, e nunca se o livro estiver reservado.</li>
 * </ul>
 */
public class BibliotecaService {

    public static final BigDecimal MULTA_DIARIA = new BigDecimal("2.00");
    public static final BigDecimal LIMITE_MULTA = new BigDecimal("20.00");
    public static final int MAX_RENOVACOES = 2;

    private final Map<String, Usuario> usuarios = new LinkedHashMap<>();
    private final Map<String, Livro> livros = new LinkedHashMap<>();
    private final Map<Long, Emprestimo> emprestimos = new LinkedHashMap<>();
    private long proximoId = 1;

    public Usuario cadastrarUsuario(String matricula, String nome, String email, TipoUsuario tipo) {
        if (usuarios.containsKey(matricula)) {
            throw new RegraNegocioException(ErroBiblioteca.DADOS_INVALIDOS);
        }
        Usuario usuario = new Usuario(matricula, nome, email, tipo);
        usuarios.put(matricula, usuario);
        return usuario;
    }

    public Livro cadastrarLivro(String isbn, String titulo, String autor) {
        if (livros.containsKey(isbn)) {
            throw new RegraNegocioException(ErroBiblioteca.DADOS_INVALIDOS);
        }
        Livro livro = new Livro(isbn, titulo, autor);
        livros.put(livro.getIsbn(), livro);
        return livro;
    }

    public Usuario buscarUsuario(String matricula) {
        Usuario usuario = usuarios.get(matricula);
        if (usuario == null) {
            throw new RegraNegocioException(ErroBiblioteca.USUARIO_NAO_ENCONTRADO);
        }
        return usuario;
    }

    public Livro buscarLivro(String isbn) {
        String chave = isbn == null ? null : isbn.replace("-", "").replace(" ", "");
        Livro livro = livros.get(chave);
        if (livro == null) {
            throw new RegraNegocioException(ErroBiblioteca.LIVRO_NAO_ENCONTRADO);
        }
        return livro;
    }

    public Emprestimo buscarEmprestimo(long id) {
        Emprestimo emprestimo = emprestimos.get(id);
        if (emprestimo == null) {
            throw new RegraNegocioException(ErroBiblioteca.EMPRESTIMO_NAO_ENCONTRADO);
        }
        return emprestimo;
    }

    public long emprestimosAtivos(String matricula) {
        return emprestimos.values().stream()
                .filter(e -> e.getMatricula().equals(matricula))
                .filter(e -> e.getStatus() != StatusEmprestimo.DEVOLVIDO)
                .count();
    }

    public boolean possuiAtraso(String matricula, LocalDate referencia) {
        return emprestimos.values().stream()
                .filter(e -> e.getMatricula().equals(matricula))
                .anyMatch(e -> e.estaAtrasado(referencia));
    }

    public Emprestimo emprestar(String matricula, String isbn, LocalDate data) {
        Usuario usuario = buscarUsuario(matricula);
        Livro livro = buscarLivro(isbn);

        if (livro.getStatus() == StatusLivro.EMPRESTADO
                || (livro.getStatus() == StatusLivro.RESERVADO
                    && !matricula.equals(livro.getReservadoPor()))) {
            throw new RegraNegocioException(ErroBiblioteca.LIVRO_INDISPONIVEL);
        }
        if (possuiAtraso(matricula, data)) {
            throw new RegraNegocioException(ErroBiblioteca.USUARIO_COM_ATRASO);
        }
        if (usuario.getMultaPendente().compareTo(LIMITE_MULTA) >= 0) {
            throw new RegraNegocioException(ErroBiblioteca.MULTA_PENDENTE);
        }
        if (emprestimosAtivos(matricula) >= usuario.getTipo().getLimiteEmprestimos()) {
            throw new RegraNegocioException(ErroBiblioteca.LIMITE_ATINGIDO);
        }

        long id = proximoId++;
        Emprestimo emprestimo = new Emprestimo(id, matricula, livro.getIsbn(), data,
                data.plusDays(usuario.getTipo().getPrazoDias()));
        emprestimos.put(id, emprestimo);
        livro.emprestar(matricula);
        return emprestimo;
    }

    public BigDecimal devolver(long emprestimoId, LocalDate dataDevolucao) {
        Emprestimo emprestimo = buscarEmprestimo(emprestimoId);
        if (emprestimo.getStatus() == StatusEmprestimo.DEVOLVIDO) {
            throw new RegraNegocioException(ErroBiblioteca.EMPRESTIMO_JA_DEVOLVIDO);
        }
        Usuario usuario = buscarUsuario(emprestimo.getMatricula());
        Livro livro = buscarLivro(emprestimo.getIsbn());

        long dias = emprestimo.diasAtraso(dataDevolucao);
        BigDecimal multa = MULTA_DIARIA.multiply(BigDecimal.valueOf(dias));

        emprestimo.registrarDevolucao(dataDevolucao);
        livro.devolver();
        if (multa.signum() > 0) {
            usuario.adicionarMulta(multa);
        }
        return multa;
    }

    public void renovar(long emprestimoId, LocalDate referencia) {
        Emprestimo emprestimo = buscarEmprestimo(emprestimoId);
        if (emprestimo.getStatus() == StatusEmprestimo.DEVOLVIDO) {
            throw new RegraNegocioException(ErroBiblioteca.EMPRESTIMO_JA_DEVOLVIDO);
        }
        Usuario usuario = buscarUsuario(emprestimo.getMatricula());
        Livro livro = buscarLivro(emprestimo.getIsbn());

        if (emprestimo.estaAtrasado(referencia)) {
            throw new RegraNegocioException(ErroBiblioteca.RENOVACAO_NAO_PERMITIDA);
        }
        if (livro.getReservadoPor() != null) {
            throw new RegraNegocioException(ErroBiblioteca.RENOVACAO_NAO_PERMITIDA);
        }
        if (emprestimo.getRenovacoes() >= MAX_RENOVACOES) {
            throw new RegraNegocioException(ErroBiblioteca.RENOVACAO_NAO_PERMITIDA);
        }

        emprestimo.renovar(usuario.getTipo().getPrazoDias());
    }

    public void reservar(String isbn, String matricula) {
        buscarUsuario(matricula);
        Livro livro = buscarLivro(isbn);
        livro.reservar(matricula);
    }

    public void pagarMulta(String matricula, BigDecimal valor) {
        buscarUsuario(matricula).pagarMulta(valor);
    }

    public List<Livro> getLivros() {
        return Collections.unmodifiableList(new ArrayList<>(livros.values()));
    }

    public List<Emprestimo> getEmprestimos() {
        return Collections.unmodifiableList(new ArrayList<>(emprestimos.values()));
    }

    public List<Emprestimo> emprestimosDoUsuario(String matricula) {
        return emprestimos.values().stream()
                .filter(e -> e.getMatricula().equals(matricula))
                .toList();
    }
}

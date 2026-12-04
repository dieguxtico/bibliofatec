package br.edu.fatec.bibliofatec;

/**
 * Livro do acervo. O ciclo de vida do exemplar e controlado por uma maquina de
 * estados: DISPONIVEL -> EMPRESTADO -> (RESERVADO) -> DISPONIVEL.
 */
public class Livro {

    private final String isbn;
    private final String titulo;
    private final String autor;
    private StatusLivro status = StatusLivro.DISPONIVEL;
    private String reservadoPor;

    public Livro(String isbn, String titulo, String autor) {
        String normalizado = isbn == null ? null : isbn.replace("-", "").replace(" ", "");
        if (normalizado == null || !normalizado.matches("^\\d{10}$|^\\d{13}$")) {
            throw new RegraNegocioException(ErroBiblioteca.DADOS_INVALIDOS);
        }
        if (titulo == null || titulo.trim().isEmpty()) {
            throw new RegraNegocioException(ErroBiblioteca.DADOS_INVALIDOS);
        }
        if (autor == null || autor.trim().isEmpty()) {
            throw new RegraNegocioException(ErroBiblioteca.DADOS_INVALIDOS);
        }
        this.isbn = normalizado;
        this.titulo = titulo.trim();
        this.autor = autor.trim();
    }

    public void reservar(String matricula) {
        if (matricula == null || matricula.trim().isEmpty()) {
            throw new RegraNegocioException(ErroBiblioteca.DADOS_INVALIDOS);
        }
        if (status == StatusLivro.RESERVADO || reservadoPor != null) {
            throw new RegraNegocioException(ErroBiblioteca.RESERVA_NAO_PERMITIDA);
        }
        reservadoPor = matricula;
        // Se o exemplar esta emprestado, a reserva apenas entra na fila: o
        // status continua EMPRESTADO ate a devolucao.
        if (status == StatusLivro.DISPONIVEL) {
            status = StatusLivro.RESERVADO;
        }
    }

    public void emprestar(String matricula) {
        if (status == StatusLivro.EMPRESTADO) {
            throw new RegraNegocioException(ErroBiblioteca.LIVRO_INDISPONIVEL);
        }
        if (status == StatusLivro.RESERVADO && !matricula.equals(reservadoPor)) {
            throw new RegraNegocioException(ErroBiblioteca.LIVRO_INDISPONIVEL);
        }
        status = StatusLivro.EMPRESTADO;
        reservadoPor = null;
    }

    public void devolver() {
        if (status != StatusLivro.EMPRESTADO) {
            throw new RegraNegocioException(ErroBiblioteca.DADOS_INVALIDOS);
        }
        status = reservadoPor == null ? StatusLivro.DISPONIVEL : StatusLivro.RESERVADO;
    }

    public void cancelarReserva() {
        if (reservadoPor == null) {
            throw new RegraNegocioException(ErroBiblioteca.RESERVA_NAO_PERMITIDA);
        }
        reservadoPor = null;
        if (status == StatusLivro.RESERVADO) {
            status = StatusLivro.DISPONIVEL;
        }
    }

    public String getIsbn() {
        return isbn;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getAutor() {
        return autor;
    }

    public StatusLivro getStatus() {
        return status;
    }

    public String getReservadoPor() {
        return reservadoPor;
    }
}

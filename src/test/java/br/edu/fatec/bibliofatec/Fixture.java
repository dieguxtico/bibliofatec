package br.edu.fatec.bibliofatec;

import java.time.LocalDate;

/** Massa de dados comum a todos os testes de unidade. */
final class Fixture {

    static final LocalDate HOJE = LocalDate.of(2026, 3, 10);
    static final String ALUNO = "2026001";
    static final String PROFESSOR = "2026002";
    static final String SERVIDOR = "2026003";

    static final String ISBN_CLEAN_CODE = "9788535902778";
    static final String ISBN_EFFECTIVE_JAVA = "9780132350884";
    static final String ISBN_DESIGN_PATTERNS = "9780201633610";
    static final String ISBN_REFACTORING = "9780321356680";
    static final String ISBN_REDES = "9788582605603";
    static final String ISBN_ALGORITMOS = "9788535290489";
    static final String ISBN_BANCO_DADOS = "9788582605610";

    final BibliotecaService service = new BibliotecaService();

    Fixture() {
        service.cadastrarUsuario(ALUNO, "Ana Souza", "ana@fatec.sp.gov.br", TipoUsuario.ALUNO);
        service.cadastrarUsuario(PROFESSOR, "Bruno Lima", "bruno@fatec.sp.gov.br", TipoUsuario.PROFESSOR);
        service.cadastrarUsuario(SERVIDOR, "Carla Dias", "carla@fatec.sp.gov.br", TipoUsuario.SERVIDOR);

        service.cadastrarLivro(ISBN_CLEAN_CODE, "Clean Code", "Robert C. Martin");
        service.cadastrarLivro(ISBN_EFFECTIVE_JAVA, "Effective Java", "Joshua Bloch");
        service.cadastrarLivro(ISBN_DESIGN_PATTERNS, "Design Patterns", "Erich Gamma");
        service.cadastrarLivro(ISBN_REFACTORING, "Refactoring", "Martin Fowler");
        service.cadastrarLivro(ISBN_REDES, "Redes de Computadores", "Andrew Tanenbaum");
        service.cadastrarLivro(ISBN_ALGORITMOS, "Algoritmos", "Thomas Cormen");
        service.cadastrarLivro(ISBN_BANCO_DADOS, "Sistemas de Banco de Dados", "Abraham Silberschatz");
    }

    Emprestimo emprestar(String matricula, String isbn) {
        return service.emprestar(matricula, isbn, HOJE);
    }

    Emprestimo emprestarAluno(String isbn) {
        return emprestar(ALUNO, isbn);
    }
}

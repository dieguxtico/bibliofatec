package br.edu.fatec.bibliofatec;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.math.BigDecimal;

import static br.edu.fatec.bibliofatec.Fixture.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("Emprestimo: limites por perfil e bloqueios")
class EmprestimoTest {

    private Fixture f;

    @BeforeEach
    void setUp() {
        f = new Fixture();
    }

    private static void assertErro(ErroBiblioteca esperado, Executable executavel) {
        RegraNegocioException ex = assertThrows(RegraNegocioException.class, executavel);
        assertEquals(esperado, ex.getErro());
    }

    @Test
    @DisplayName("CT-06: aluno empresta livro disponivel por 7 dias")
    void alunoEmprestaLivroDisponivel() {
        Emprestimo e = f.emprestarAluno(ISBN_CLEAN_CODE);

        assertEquals(StatusEmprestimo.ATIVO, e.getStatus());
        assertEquals(HOJE.plusDays(7), e.getDataPrevista());
        assertEquals(StatusLivro.EMPRESTADO, f.service.buscarLivro(ISBN_CLEAN_CODE).getStatus());
        assertEquals(1, f.service.emprestimosAtivos(ALUNO));
    }

    @Test
    @DisplayName("CT-07: aluno pode manter exatamente 3 emprestimos simultaneos")
    void alunoNoLimiteExato() {
        f.emprestarAluno(ISBN_CLEAN_CODE);
        f.emprestarAluno(ISBN_EFFECTIVE_JAVA);
        f.emprestarAluno(ISBN_DESIGN_PATTERNS);

        assertEquals(3, f.service.emprestimosAtivos(ALUNO));
    }

    @Test
    @DisplayName("CT-08: quarto emprestimo do aluno e bloqueado (valor limite)")
    void alunoAcimaDoLimiteEhBloqueado() {
        f.emprestarAluno(ISBN_CLEAN_CODE);
        f.emprestarAluno(ISBN_EFFECTIVE_JAVA);
        f.emprestarAluno(ISBN_DESIGN_PATTERNS);

        assertErro(ErroBiblioteca.LIMITE_ATINGIDO,
                () -> f.emprestarAluno(ISBN_REFACTORING));
    }

    @Test
    @DisplayName("Professor pode manter 5 emprestimos e o sexto e bloqueado")
    void limiteDoProfessor() {
        f.emprestar(PROFESSOR, ISBN_CLEAN_CODE);
        f.emprestar(PROFESSOR, ISBN_EFFECTIVE_JAVA);
        f.emprestar(PROFESSOR, ISBN_DESIGN_PATTERNS);
        f.emprestar(PROFESSOR, ISBN_REFACTORING);
        f.emprestar(PROFESSOR, ISBN_REDES);

        assertErro(ErroBiblioteca.LIMITE_ATINGIDO,
                () -> f.emprestar(PROFESSOR, ISBN_ALGORITMOS));
        assertEquals(HOJE.plusDays(21),
                f.service.emprestimosDoUsuario(PROFESSOR).get(0).getDataPrevista());
    }

    @Test
    @DisplayName("Servidor pode manter 4 emprestimos e o quinto e bloqueado")
    void limiteDoServidor() {
        f.emprestar(SERVIDOR, ISBN_CLEAN_CODE);
        f.emprestar(SERVIDOR, ISBN_EFFECTIVE_JAVA);
        f.emprestar(SERVIDOR, ISBN_DESIGN_PATTERNS);
        f.emprestar(SERVIDOR, ISBN_REFACTORING);

        assertErro(ErroBiblioteca.LIMITE_ATINGIDO,
                () -> f.emprestar(SERVIDOR, ISBN_REDES));
    }

    @Test
    @DisplayName("CT-09: livro ja emprestado nao pode ser emprestado de novo")
    void livroIndisponivel() {
        f.emprestarAluno(ISBN_CLEAN_CODE);

        assertErro(ErroBiblioteca.LIVRO_INDISPONIVEL,
                () -> f.emprestar(PROFESSOR, ISBN_CLEAN_CODE));
    }

    @Test
    @DisplayName("Livro reservado por outro usuario nao pode ser emprestado")
    void livroReservadoParaOutro() {
        f.emprestarAluno(ISBN_CLEAN_CODE);
        f.service.reservar(ISBN_CLEAN_CODE, PROFESSOR);
        f.service.devolver(1, HOJE);

        assertErro(ErroBiblioteca.LIVRO_INDISPONIVEL,
                () -> f.emprestar(ALUNO, ISBN_CLEAN_CODE));
    }

    @Test
    @DisplayName("Livro reservado pode ser emprestado para o dono da reserva")
    void livroReservadoParaProprioUsuario() {
        f.emprestarAluno(ISBN_CLEAN_CODE);
        f.service.reservar(ISBN_CLEAN_CODE, PROFESSOR);
        f.service.devolver(1, HOJE);

        Emprestimo e = f.emprestar(PROFESSOR, ISBN_CLEAN_CODE);

        assertEquals(StatusLivro.EMPRESTADO, f.service.buscarLivro(ISBN_CLEAN_CODE).getStatus());
        assertEquals(PROFESSOR, e.getMatricula());
    }

    @Test
    @DisplayName("CT-11: usuario com emprestimo atrasado fica bloqueado")
    void usuarioComAtrasoNaoEmpresta() {
        f.service.emprestar(ALUNO, ISBN_CLEAN_CODE, HOJE.minusDays(9));

        assertErro(ErroBiblioteca.USUARIO_COM_ATRASO,
                () -> f.emprestarAluno(ISBN_EFFECTIVE_JAVA));
    }

    @Test
    @DisplayName("CT-10: multa de exatamente R$ 20,00 bloqueia novo emprestimo")
    void multaNoLimiteBloqueia() {
        f.service.buscarUsuario(ALUNO).adicionarMulta(new BigDecimal("20.00"));

        assertErro(ErroBiblioteca.MULTA_PENDENTE,
                () -> f.emprestarAluno(ISBN_CLEAN_CODE));
    }

    @Test
    @DisplayName("Multa de R$ 19,99 ainda permite emprestimo")
    void multaAbaixoDoLimitePermite() {
        f.service.buscarUsuario(ALUNO).adicionarMulta(new BigDecimal("19.99"));

        Emprestimo e = f.emprestarAluno(ISBN_CLEAN_CODE);

        assertEquals(StatusEmprestimo.ATIVO, e.getStatus());
    }

    @Test
    @DisplayName("Devolucao libera vaga no limite de emprestimos")
    void devolucaoLiberaVaga() {
        f.emprestarAluno(ISBN_CLEAN_CODE);
        Emprestimo segundo = f.emprestarAluno(ISBN_EFFECTIVE_JAVA);
        f.emprestarAluno(ISBN_DESIGN_PATTERNS);
        f.service.devolver(segundo.getId(), HOJE.plusDays(2));

        Emprestimo quarto = f.emprestarAluno(ISBN_REFACTORING);

        assertEquals(StatusEmprestimo.ATIVO, quarto.getStatus());
    }

    @Test
    @DisplayName("Usuario ou livro inexistente geram erro de negocio")
    void recursosInexistentes() {
        assertErro(ErroBiblioteca.USUARIO_NAO_ENCONTRADO,
                () -> f.service.emprestar("9999999", ISBN_CLEAN_CODE, HOJE));
        assertErro(ErroBiblioteca.LIVRO_NAO_ENCONTRADO,
                () -> f.service.emprestar(ALUNO, "9780000000002", HOJE));
        assertErro(ErroBiblioteca.EMPRESTIMO_NAO_ENCONTRADO,
                () -> f.service.buscarEmprestimo(999));
    }
}

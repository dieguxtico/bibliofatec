package br.edu.fatec.bibliofatec;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.math.BigDecimal;

import static br.edu.fatec.bibliofatec.Fixture.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("Renovacao e reserva: transicao de estados")
class RenovacaoReservaTest {

    private Fixture f;
    private Emprestimo emprestimo;

    @BeforeEach
    void setUp() {
        f = new Fixture();
        emprestimo = f.emprestarAluno(ISBN_CLEAN_CODE); // previsao 17/03
    }

    private static void assertErro(ErroBiblioteca esperado, Executable executavel) {
        assertEquals(esperado, assertThrows(RegraNegocioException.class, executavel).getErro());
    }

    @Test
    @DisplayName("CT-14: renovacao valida estende o prazo em 7 dias")
    void renovacaoValida() {
        f.service.renovar(emprestimo.getId(), HOJE.plusDays(2));

        assertEquals(HOJE.plusDays(14), emprestimo.getDataPrevista());
        assertEquals(1, emprestimo.getRenovacoes());
        assertEquals(StatusEmprestimo.RENOVADO, emprestimo.getStatus());
    }

    @Test
    @DisplayName("CT-16: terceira renovacao e bloqueada")
    void limiteDeRenovacoes() {
        f.service.renovar(emprestimo.getId(), HOJE);
        f.service.renovar(emprestimo.getId(), HOJE);
        assertEquals(2, emprestimo.getRenovacoes());

        assertErro(ErroBiblioteca.RENOVACAO_NAO_PERMITIDA,
                () -> f.service.renovar(emprestimo.getId(), HOJE));
    }

    @Test
    @DisplayName("Emprestimo atrasado nao pode ser renovado")
    void renovacaoDeAtrasadoEhBloqueada() {
        assertErro(ErroBiblioteca.RENOVACAO_NAO_PERMITIDA,
                () -> f.service.renovar(emprestimo.getId(), HOJE.plusDays(9)));
    }

    @Test
    @DisplayName("CT-15: livro com reserva ativa nao pode ser renovado")
    void renovacaoComReservaEhBloqueada() {
        f.service.reservar(ISBN_CLEAN_CODE, PROFESSOR);

        assertErro(ErroBiblioteca.RENOVACAO_NAO_PERMITIDA,
                () -> f.service.renovar(emprestimo.getId(), HOJE.plusDays(1)));
    }

    @Test
    @DisplayName("Emprestimo devolvido nao pode ser renovado")
    void renovacaoAposDevolucao() {
        f.service.devolver(emprestimo.getId(), HOJE);

        assertErro(ErroBiblioteca.EMPRESTIMO_JA_DEVOLVIDO,
                () -> f.service.renovar(emprestimo.getId(), HOJE));
    }

    @Test
    @DisplayName("CT-17: reserva de livro disponivel cria a reserva")
    void reservaLivroDisponivel() {
        f.service.reservar(ISBN_EFFECTIVE_JAVA, PROFESSOR);

        Livro livro = f.service.buscarLivro(ISBN_EFFECTIVE_JAVA);
        assertEquals(StatusLivro.RESERVADO, livro.getStatus());
        assertEquals(PROFESSOR, livro.getReservadoPor());
    }

    @Test
    @DisplayName("Reserva duplicada e rejeitada")
    void reservaDuplicada() {
        f.service.reservar(ISBN_EFFECTIVE_JAVA, PROFESSOR);

        assertErro(ErroBiblioteca.RESERVA_NAO_PERMITIDA,
                () -> f.service.reservar(ISBN_EFFECTIVE_JAVA, ALUNO));
    }

    @Test
    @DisplayName("Reserva exige usuario cadastrado")
    void reservaExigeUsuario() {
        assertErro(ErroBiblioteca.USUARIO_NAO_ENCONTRADO,
                () -> f.service.reservar(ISBN_EFFECTIVE_JAVA, "9999999"));
    }

    @Test
    @DisplayName("Cancelamento da reserva devolve o livro ao acervo")
    void cancelamentoDeReserva() {
        f.service.reservar(ISBN_EFFECTIVE_JAVA, PROFESSOR);

        f.service.buscarLivro(ISBN_EFFECTIVE_JAVA).cancelarReserva();

        assertEquals(StatusLivro.DISPONIVEL, f.service.buscarLivro(ISBN_EFFECTIVE_JAVA).getStatus());
        assertNull(f.service.buscarLivro(ISBN_EFFECTIVE_JAVA).getReservadoPor());
    }

    @Test
    @DisplayName("Reserva feita durante emprestimo espera a devolucao (fila)")
    void reservaDuranteEmprestimo() {
        f.service.reservar(ISBN_CLEAN_CODE, PROFESSOR);

        BigDecimal multa = f.service.devolver(emprestimo.getId(), HOJE.plusDays(1));

        assertEquals(0, BigDecimal.ZERO.compareTo(multa));
        assertEquals(StatusLivro.RESERVADO, f.service.buscarLivro(ISBN_CLEAN_CODE).getStatus());
        assertEquals(PROFESSOR, f.service.buscarLivro(ISBN_CLEAN_CODE).getReservadoPor());
    }
}

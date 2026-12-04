package br.edu.fatec.bibliofatec;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.LocalDate;

import static br.edu.fatec.bibliofatec.Fixture.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("Devolucao e multa: particao de equivalencia e valor limite")
class DevolucaoMultaTest {

    private Fixture f;
    private Emprestimo emprestimo;

    @BeforeEach
    void setUp() {
        f = new Fixture();
        // Emprestado em 10/03/2026, previsao de devolucao em 17/03/2026 (aluno).
        emprestimo = f.emprestarAluno(ISBN_CLEAN_CODE);
    }

    private static void assertErro(ErroBiblioteca esperado, Executable executavel) {
        assertEquals(esperado, assertThrows(RegraNegocioException.class, executavel).getErro());
    }

    @ParameterizedTest(name = "devolucao em {0} gera multa de R$ {1}")
    @CsvSource({
            "2026-03-17, 0.00",   // valor limite inferior: ultimo dia sem multa
            "2026-03-18, 2.00",   // primeiro dia de atraso
            "2026-03-22, 10.00",  // meio da faixa
            "2026-03-27, 20.00",  // limite de bloqueio
            "2026-03-28, 22.00"   // acima do limite
    })
    @DisplayName("CT-11/CT-12: multa de R$ 2,00 por dia, sem tolerancia")
    void calculaMultaPorDiaDeAtraso(String data, BigDecimal esperado) {
        BigDecimal multa = f.service.devolver(emprestimo.getId(), LocalDate.parse(data));

        assertEquals(0, esperado.compareTo(multa),
                "multa esperada " + esperado + " mas obtida " + multa);
        assertEquals(0, esperado.compareTo(
                f.service.buscarUsuario(ALUNO).getMultaPendente()));
    }

    @Test
    @DisplayName("CT-13: devolucao no prazo nao gera multa e libera o livro")
    void devolucaoNoPrazo() {
        BigDecimal multa = f.service.devolver(emprestimo.getId(), LocalDate.of(2026, 3, 15));

        assertEquals(0, BigDecimal.ZERO.compareTo(multa));
        assertEquals(StatusEmprestimo.DEVOLVIDO, emprestimo.getStatus());
        assertEquals(StatusLivro.DISPONIVEL, f.service.buscarLivro(ISBN_CLEAN_CODE).getStatus());
    }

    @Test
    @DisplayName("Devolucao antecipada tambem zera a multa")
    void devolucaoAntecipada() {
        BigDecimal multa = f.service.devolver(emprestimo.getId(), HOJE.plusDays(1));

        assertEquals(0, BigDecimal.ZERO.compareTo(multa));
    }

    @Test
    @DisplayName("Multas de devolucoes diferentes se acumulam")
    void multasAcumulam() {
        BigDecimal primeira = f.service.devolver(emprestimo.getId(), LocalDate.of(2026, 3, 18));

        Emprestimo segundo = f.emprestarAluno(ISBN_EFFECTIVE_JAVA);
        BigDecimal segunda = f.service.devolver(segundo.getId(), LocalDate.of(2026, 3, 19));
        f.emprestarAluno(ISBN_DESIGN_PATTERNS);
        Emprestimo terceiro = f.service.buscarEmprestimo(3);
        BigDecimal terceira = f.service.devolver(terceiro.getId(), LocalDate.of(2026, 3, 19));

        assertEquals(0, new BigDecimal("2.00").compareTo(primeira));
        assertEquals(0, new BigDecimal("4.00").compareTo(segunda));
        assertEquals(0, new BigDecimal("4.00").compareTo(terceira));
        assertEquals(0, new BigDecimal("10.00").compareTo(
                f.service.buscarUsuario(ALUNO).getMultaPendente()));
    }

    @Test
    @DisplayName("Emprestimo nao pode ser devolvido duas vezes")
    void devolucaoDuplicada() {
        f.service.devolver(emprestimo.getId(), HOJE.plusDays(1));

        assertErro(ErroBiblioteca.EMPRESTIMO_JA_DEVOLVIDO,
                () -> f.service.devolver(emprestimo.getId(), HOJE.plusDays(2)));
    }

    @Test
    @DisplayName("Multa acumulada de R$ 20,00 bloqueia o proximo emprestimo")
    void multaAcumuladaBloqueia() {
        f.service.devolver(emprestimo.getId(), LocalDate.of(2026, 3, 27));

        assertErro(ErroBiblioteca.MULTA_PENDENTE,
                () -> f.emprestarAluno(ISBN_EFFECTIVE_JAVA));
    }

    @Test
    @DisplayName("Pagamento parcial abaixo do limite libera o usuario")
    void pagamentoParcialLibera() {
        f.service.devolver(emprestimo.getId(), LocalDate.of(2026, 3, 27));
        f.service.pagarMulta(ALUNO, new BigDecimal("2.00"));

        Emprestimo novo = f.emprestarAluno(ISBN_EFFECTIVE_JAVA);

        assertEquals(StatusEmprestimo.ATIVO, novo.getStatus());
        assertEquals(0, new BigDecimal("18.00").compareTo(
                f.service.buscarUsuario(ALUNO).getMultaPendente()));
    }

    @Test
    @DisplayName("CT-18: devolucao com reserva ativa mantem o exemplar retido")
    void devolucaoComReserva() {
        f.service.reservar(ISBN_CLEAN_CODE, PROFESSOR);

        f.service.devolver(emprestimo.getId(), HOJE.plusDays(3));

        Livro livro = f.service.buscarLivro(ISBN_CLEAN_CODE);
        assertEquals(StatusLivro.RESERVADO, livro.getStatus());
        assertEquals(PROFESSOR, livro.getReservadoPor());
    }
}

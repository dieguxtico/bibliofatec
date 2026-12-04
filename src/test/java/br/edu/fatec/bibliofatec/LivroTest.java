package br.edu.fatec.bibliofatec;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("Livro: validacao e ciclo de vida do exemplar")
class LivroTest {

    @Test
    @DisplayName("ISBN com hifen e normalizado para apenas digitos")
    void normalizaIsbn() {
        Livro livro = new Livro("978-85-359-0277-8", "Clean Code", "Robert C. Martin");

        assertEquals("9788535902778", livro.getIsbn());
        assertEquals(StatusLivro.DISPONIVEL, livro.getStatus());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"123", "123456789", "12345678901", "12345678901234", "978ABC5902778"})
    @DisplayName("CT-19: ISBN que nao tem 10 ou 13 digitos e rejeitado")
    void rejeitaIsbnInvalido(String isbn) {
        assertThrows(RegraNegocioException.class,
                () -> new Livro(isbn, "Clean Code", "Robert C. Martin"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @DisplayName("Titulo e autor sao obrigatorios")
    void rejeitaTituloEAutorVazios(String vazio) {
        assertThrows(RegraNegocioException.class, () -> new Livro("9788535902778", vazio, "Autor"));
        assertThrows(RegraNegocioException.class, () -> new Livro("9788535902778", "Titulo", vazio));
    }

    @Test
    @DisplayName("CT-17: reserva de livro disponivel muda o status para RESERVADO")
    void reservaLivroDisponivel() {
        Livro livro = new Livro("9788535902778", "Clean Code", "Robert C. Martin");

        livro.reservar("2026001");

        assertEquals(StatusLivro.RESERVADO, livro.getStatus());
        assertEquals("2026001", livro.getReservadoPor());
    }

    @Test
    @DisplayName("Uma segunda reserva no mesmo exemplar e rejeitada")
    void rejeitaReservaDuplicada() {
        Livro livro = new Livro("9788535902778", "Clean Code", "Robert C. Martin");
        livro.reservar("2026001");

        assertThrows(RegraNegocioException.class, () -> livro.reservar("2026002"));
    }

    @Test
    @DisplayName("Livro reservado so pode ser emprestado para quem reservou")
    void respeitaDonoDaReserva() {
        Livro livro = new Livro("9788535902778", "Clean Code", "Robert C. Martin");
        livro.reservar("2026001");

        assertThrows(RegraNegocioException.class, () -> livro.emprestar("2026002"));
        livro.emprestar("2026001");

        assertEquals(StatusLivro.EMPRESTADO, livro.getStatus());
        assertNull(livro.getReservadoPor());
    }

    @Test
    @DisplayName("CT-18: devolucao de exemplar com reserva mantem o livro retido")
    void devolucaoComReservaRetemExemplar() {
        Livro livro = new Livro("9788535902778", "Clean Code", "Robert C. Martin");
        livro.emprestar("2026001");
        livro.reservar("2026002");

        livro.devolver();

        assertEquals(StatusLivro.RESERVADO, livro.getStatus());
        assertEquals("2026002", livro.getReservadoPor());
    }

    @Test
    @DisplayName("Devolucao sem emprestimo ativo e inconsistente")
    void rejeitaDevolucaoSemEmprestimo() {
        Livro livro = new Livro("9788535902778", "Clean Code", "Robert C. Martin");

        assertThrows(RegraNegocioException.class, livro::devolver);
    }

    @Test
    @DisplayName("Cancelamento de reserva libera o exemplar")
    void cancelaReserva() {
        Livro livro = new Livro("9788535902778", "Clean Code", "Robert C. Martin");
        livro.reservar("2026001");

        livro.cancelarReserva();

        assertEquals(StatusLivro.DISPONIVEL, livro.getStatus());
        assertNull(livro.getReservadoPor());
    }
}

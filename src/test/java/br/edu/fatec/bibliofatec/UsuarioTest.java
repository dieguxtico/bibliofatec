package br.edu.fatec.bibliofatec;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("Usuario: validacao de cadastro e multa")
class UsuarioTest {

    @Test
    @DisplayName("CT-04: cadastro valido cria usuario com multa zero")
    void criaUsuarioValido() {
        Usuario u = new Usuario("2026123", "Marina Alves", "marina.alves@fatec.sp.gov.br",
                TipoUsuario.ALUNO);

        assertEquals("2026123", u.getMatricula());
        assertEquals("Marina Alves", u.getNome());
        assertEquals(TipoUsuario.ALUNO, u.getTipo());
        assertEquals(BigDecimal.ZERO, u.getMultaPendente());
    }

    @ParameterizedTest
    @ValueSource(strings = {"123456", "12345678", "ABCDEFG", "2026-01", " 2026001"})
    @DisplayName("CT-05: matriculas fora do padrao de 7 digitos sao rejeitadas")
    void rejeitaMatriculaInvalida(String matricula) {
        assertThrows(RegraNegocioException.class,
                () -> new Usuario(matricula, "Marina Alves", "marina@fatec.sp.gov.br", TipoUsuario.ALUNO));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"ana@", "ana.com", "@fatec.br", "ana@@fatec.br", "ana silva@fatec.br"})
    @DisplayName("CT-06: e-mails invalidos sao rejeitados")
    void rejeitaEmailInvalido(String email) {
        assertThrows(RegraNegocioException.class,
                () -> new Usuario("2026001", "Ana Souza", email, TipoUsuario.ALUNO));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "  ", "Jo"})
    @DisplayName("Nome com menos de 3 caracteres e rejeitado")
    void rejeitaNomeCurto(String nome) {
        assertThrows(RegraNegocioException.class,
                () -> new Usuario("2026001", nome, "ana@fatec.sp.gov.br", TipoUsuario.ALUNO));
    }

    @Test
    @DisplayName("Tipo de usuario nulo e rejeitado")
    void rejeitaTipoNulo() {
        assertThrows(RegraNegocioException.class,
                () -> new Usuario("2026001", "Ana Souza", "ana@fatec.sp.gov.br", null));
    }

    @Test
    @DisplayName("CT-10 (parte): multa acumulada e cobrada corretamente")
    void acumulaMulta() {
        Usuario u = new Usuario("2026001", "Ana Souza", "ana@fatec.sp.gov.br", TipoUsuario.ALUNO);

        u.adicionarMulta(new BigDecimal("8.00"));
        u.adicionarMulta(new BigDecimal("12.00"));

        assertEquals(new BigDecimal("20.00"), u.getMultaPendente());
    }

    @Test
    @DisplayName("Pagamento abate a multa sem deixar saldo negativo")
    void pagaMultaParcial() {
        Usuario u = new Usuario("2026001", "Ana Souza", "ana@fatec.sp.gov.br", TipoUsuario.ALUNO);
        u.adicionarMulta(new BigDecimal("10.00"));

        u.pagarMulta(new BigDecimal("4.50"));

        assertEquals(new BigDecimal("5.50"), u.getMultaPendente());
    }

    @Test
    @DisplayName("Pagamento maior que a divida e rejeitado")
    void rejeitaPagamentoAcimaDaDivida() {
        Usuario u = new Usuario("2026001", "Ana Souza", "ana@fatec.sp.gov.br", TipoUsuario.ALUNO);
        u.adicionarMulta(new BigDecimal("5.00"));

        assertThrows(RegraNegocioException.class, () -> u.pagarMulta(new BigDecimal("6.00")));
    }

    @Test
    @DisplayName("Valores negativos de multa sao rejeitados")
    void rejeitaValorNegativo() {
        Usuario u = new Usuario("2026001", "Ana Souza", "ana@fatec.sp.gov.br", TipoUsuario.ALUNO);

        assertThrows(RegraNegocioException.class, () -> u.adicionarMulta(new BigDecimal("-1.00")));
        assertThrows(RegraNegocioException.class, () -> u.pagarMulta(new BigDecimal("-1.00")));
    }
}

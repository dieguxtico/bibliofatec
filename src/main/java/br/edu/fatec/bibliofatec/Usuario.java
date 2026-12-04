package br.edu.fatec.bibliofatec;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Usuario da biblioteca. A matricula possui exatamente 7 digitos (padrao FATEC)
 * e o e-mail precisa ter formato valido. A multa pendente nunca pode ficar
 * negativa.
 */
public class Usuario {

    private static final Pattern MATRICULA = Pattern.compile("^\\d{7}$");
    private static final Pattern EMAIL =
            Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");

    private final String matricula;
    private final String nome;
    private final String email;
    private final TipoUsuario tipo;
    private BigDecimal multaPendente = BigDecimal.ZERO;

    public Usuario(String matricula, String nome, String email, TipoUsuario tipo) {
        if (matricula == null || !MATRICULA.matcher(matricula).matches()) {
            throw new RegraNegocioException(ErroBiblioteca.DADOS_INVALIDOS);
        }
        if (nome == null || nome.trim().length() < 3) {
            throw new RegraNegocioException(ErroBiblioteca.DADOS_INVALIDOS);
        }
        if (email == null || !EMAIL.matcher(email).matches()) {
            throw new RegraNegocioException(ErroBiblioteca.DADOS_INVALIDOS);
        }
        if (tipo == null) {
            throw new RegraNegocioException(ErroBiblioteca.DADOS_INVALIDOS);
        }
        this.matricula = matricula;
        this.nome = nome.trim();
        this.email = email;
        this.tipo = tipo;
    }

    public void adicionarMulta(BigDecimal valor) {
        if (valor == null || valor.signum() < 0) {
            throw new RegraNegocioException(ErroBiblioteca.DADOS_INVALIDOS);
        }
        multaPendente = multaPendente.add(valor);
    }

    public void pagarMulta(BigDecimal valor) {
        if (valor == null || valor.signum() <= 0 || valor.compareTo(multaPendente) > 0) {
            throw new RegraNegocioException(ErroBiblioteca.DADOS_INVALIDOS);
        }
        multaPendente = multaPendente.subtract(valor);
    }

    public String getMatricula() {
        return matricula;
    }

    public String getNome() {
        return nome;
    }

    public String getEmail() {
        return email;
    }

    public TipoUsuario getTipo() {
        return tipo;
    }

    public BigDecimal getMultaPendente() {
        return multaPendente;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Usuario)) {
            return false;
        }
        return matricula.equals(((Usuario) o).matricula);
    }

    @Override
    public int hashCode() {
        return Objects.hash(matricula);
    }
}

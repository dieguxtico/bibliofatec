package br.edu.fatec.bibliofatec;

/** Excecao de regra de negocio: sempre carrega um codigo de {@link ErroBiblioteca}. */
public class RegraNegocioException extends RuntimeException {

    private final ErroBiblioteca erro;

    public RegraNegocioException(ErroBiblioteca erro) {
        super(erro.getMensagem());
        this.erro = erro;
    }

    public ErroBiblioteca getErro() {
        return erro;
    }
}

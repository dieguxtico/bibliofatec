package br.edu.fatec.bibliofatec;

/**
 * Catalogo de erros de negocio. Cada erro tem codigo estavel (usado pela API e
 * pelos testes) e uma mensagem em portugues para o usuario final.
 */
public enum ErroBiblioteca {

    USUARIO_NAO_ENCONTRADO("Usuario nao encontrado"),
    LIVRO_NAO_ENCONTRADO("Livro nao encontrado"),
    LIVRO_INDISPONIVEL("Livro indisponivel para emprestimo"),
    USUARIO_COM_ATRASO("Usuario possui emprestimo em atraso"),
    MULTA_PENDENTE("Usuario possui multa pendente acima do limite"),
    LIMITE_ATINGIDO("Limite de emprestimos simultaneos atingido"),
    EMPRESTIMO_NAO_ENCONTRADO("Emprestimo nao encontrado"),
    EMPRESTIMO_JA_DEVOLVIDO("Emprestimo ja foi devolvido"),
    RENOVACAO_NAO_PERMITIDA("Renovacao nao permitida"),
    RESERVA_NAO_PERMITIDA("Reserva nao permitida"),
    DADOS_INVALIDOS("Dados invalidos");

    private final String mensagem;

    ErroBiblioteca(String mensagem) {
        this.mensagem = mensagem;
    }

    public String getMensagem() {
        return mensagem;
    }
}

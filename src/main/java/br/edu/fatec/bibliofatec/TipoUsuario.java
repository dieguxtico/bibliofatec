package br.edu.fatec.bibliofatec;

/** Perfil do usuario e as regras de emprestimo associadas. */
public enum TipoUsuario {

    ALUNO(3, 7),
    SERVIDOR(4, 14),
    PROFESSOR(5, 21);

    private final int limiteEmprestimos;
    private final int prazoDias;

    TipoUsuario(int limiteEmprestimos, int prazoDias) {
        this.limiteEmprestimos = limiteEmprestimos;
        this.prazoDias = prazoDias;
    }

    public int getLimiteEmprestimos() {
        return limiteEmprestimos;
    }

    public int getPrazoDias() {
        return prazoDias;
    }
}

package br.edu.fatec.bibliofatec;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Emprestimo de um exemplar para um usuario. */
public class Emprestimo {

    private final long id;
    private final String matricula;
    private final String isbn;
    private final LocalDate dataEmprestimo;
    private LocalDate dataPrevista;
    private LocalDate dataDevolucao;
    private int renovacoes;
    private StatusEmprestimo status = StatusEmprestimo.ATIVO;

    public Emprestimo(long id, String matricula, String isbn,
                      LocalDate dataEmprestimo, LocalDate dataPrevista) {
        this.id = id;
        this.matricula = matricula;
        this.isbn = isbn;
        this.dataEmprestimo = dataEmprestimo;
        this.dataPrevista = dataPrevista;
    }

    /** Dias corridos de atraso em relacao a data prevista (0 se ainda no prazo). */
    public long diasAtraso(LocalDate referencia) {
        if (referencia == null || !referencia.isAfter(dataPrevista)) {
            return 0;
        }
        return ChronoUnit.DAYS.between(dataPrevista, referencia);
    }

    public boolean estaAtrasado(LocalDate referencia) {
        return dataDevolucao == null && diasAtraso(referencia) > 0;
    }

    public void registrarDevolucao(LocalDate data) {
        this.dataDevolucao = data;
        this.status = StatusEmprestimo.DEVOLVIDO;
    }

    public void renovar(int prazoDias) {
        this.dataPrevista = this.dataPrevista.plusDays(prazoDias);
        this.renovacoes++;
        this.status = StatusEmprestimo.RENOVADO;
    }

    public long getId() {
        return id;
    }

    public String getMatricula() {
        return matricula;
    }

    public String getIsbn() {
        return isbn;
    }

    public LocalDate getDataEmprestimo() {
        return dataEmprestimo;
    }

    public LocalDate getDataPrevista() {
        return dataPrevista;
    }

    public LocalDate getDataDevolucao() {
        return dataDevolucao;
    }

    public int getRenovacoes() {
        return renovacoes;
    }

    public StatusEmprestimo getStatus() {
        return status;
    }
}

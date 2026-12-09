package br.uece.clinica.model;

import java.time.LocalDateTime;

public class Avaliacao {
    private final long id;
    private final long consultaId;
    private final int estrelas;
    private final String texto;
    private final LocalDateTime criadaEm;

    public Avaliacao(long id, long consultaId, int estrelas, String texto, LocalDateTime criadaEm) {
        this.id = id;
        this.consultaId = consultaId;
        this.estrelas = estrelas;
        this.texto = texto;
        this.criadaEm = criadaEm;
    }

    public long getId() { return id; }
    public long getConsultaId() { return consultaId; }
    public int getEstrelas() { return estrelas; }
    public String getTexto() { return texto; }
    public LocalDateTime getCriadaEm() { return criadaEm; }
}

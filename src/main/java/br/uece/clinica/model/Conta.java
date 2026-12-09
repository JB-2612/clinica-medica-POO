package br.uece.clinica.model;

import java.math.BigDecimal;

public class Conta {
    private final long id;
    private final long pacienteId;
    private final long consultaId;
    private final BigDecimal valor;
    private boolean paga;

    public Conta(long id, long pacienteId, long consultaId, BigDecimal valor, boolean paga) {
        this.id = id;
        this.pacienteId = pacienteId;
        this.consultaId = consultaId;
        this.valor = valor;
        this.paga = paga;
    }

    public long getId() { return id; }
    public long getPacienteId() { return pacienteId; }
    public long getConsultaId() { return consultaId; }
    public BigDecimal getValor() { return valor; }
    public boolean isPaga() { return paga; }

    public void pagar() {
        paga = true;
    }
}

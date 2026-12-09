package br.uece.clinica.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Consulta {
    private final long id;
    private final long medicoId;
    private final long pacienteId;
    private final LocalDate data;
    private EstadoConsulta estado;
    private DetalhesClinicos detalhes;
    private BigDecimal valorCobrado;

    
    public Consulta(long id, long medicoId, long pacienteId, LocalDate data) {
        this(id, medicoId, pacienteId, data, EstadoConsulta.AGENDADA,
                new DetalhesClinicos("", "", "", "", "", ""), BigDecimal.ZERO);
    }

    public Consulta(long id, long medicoId, long pacienteId, LocalDate data, EstadoConsulta estado,
                    DetalhesClinicos detalhes, BigDecimal valorCobrado) {
        this.id = id;
        this.medicoId = medicoId;
        this.pacienteId = pacienteId;
        this.data = data;
        this.estado = estado;
        this.detalhes = detalhes;
        this.valorCobrado = valorCobrado;
    }

    public long getId() { return id; }
    public long getMedicoId() { return medicoId; }
    public long getPacienteId() { return pacienteId; }
    public LocalDate getData() { return data; }
    public EstadoConsulta getEstado() { return estado; }
    public DetalhesClinicos getDetalhes() { return detalhes; }
    public BigDecimal getValorCobrado() { return valorCobrado; }

    
    public void cancelar() {
        estado = EstadoConsulta.CANCELADA;
    }

    public void realizar(DetalhesClinicos detalhes, BigDecimal valorCobrado) {
        this.detalhes = detalhes;
        this.valorCobrado = valorCobrado;
        this.estado = EstadoConsulta.REALIZADA;
    }
}
